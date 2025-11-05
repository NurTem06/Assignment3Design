package org.example;

import org.json.JSONArray;
import org.json.JSONObject;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public class Main {

    static class Edge implements Comparable<Edge> {
        String from, to;
        int weight;
        Edge(String f, String t, int w) { from = f; to = t; weight = w; }
        public int compareTo(Edge e) { return Integer.compare(this.weight, e.weight); }
    }

    static class UnionFind {
        private final Map<String, String> parent = new HashMap<>();
        int operations = 0;
        void makeSet(Collection<String> nodes) { for (String n : nodes) parent.put(n, n); }
        String find(String node) {
            operations++;
            if (!parent.get(node).equals(node))
                parent.put(node, find(parent.get(node)));
            return parent.get(node);
        }
        void union(String a, String b) {
            operations++;
            String pa = find(a), pb = find(b);
            if (!pa.equals(pb)) parent.put(pa, pb);
        }
    }

    // -------- Kruskal -----------
    static JSONObject kruskal(List<String> nodes, List<Edge> edges) {
        long start = System.nanoTime();
        UnionFind uf = new UnionFind();
        uf.makeSet(nodes);
        Collections.sort(edges);
        List<Edge> mst = new ArrayList<>();
        int totalCost = 0;
        for (Edge e : edges) {
            if (!uf.find(e.from).equals(uf.find(e.to))) {
                uf.union(e.from, e.to);
                mst.add(e);
                totalCost += e.weight;
            }
        }
        long end = System.nanoTime();
        double timeMs = (end - start) / 1_000_000.0;
        return makeResult(mst, totalCost, uf.operations, timeMs);
    }

    // -------- Prim -----------
    static JSONObject prim(List<String> nodes, List<Edge> edges) {
        long start = System.nanoTime();
        Map<String, List<Edge>> adj = new HashMap<>();
        for (String n : nodes) adj.put(n, new ArrayList<>());
        for (Edge e : edges) {
            adj.get(e.from).add(e);
            adj.get(e.to).add(new Edge(e.to, e.from, e.weight));
        }
        Set<String> visited = new HashSet<>();
        List<Edge> mst = new ArrayList<>();
        PriorityQueue<Edge> pq = new PriorityQueue<>();
        int totalCost = 0, operations = 0;

        String startNode = nodes.get(0);
        visited.add(startNode);
        pq.addAll(adj.get(startNode));

        while (!pq.isEmpty() && visited.size() < nodes.size()) {
            Edge e = pq.poll();
            operations++;
            if (visited.contains(e.to)) continue;
            visited.add(e.to);
            mst.add(e);
            totalCost += e.weight;
            for (Edge next : adj.get(e.to)) {
                if (!visited.contains(next.to)) pq.add(next);
            }
        }

        long end = System.nanoTime();
        double timeMs = (end - start) / 1_000_000.0;
        return makeResult(mst, totalCost, operations, timeMs);
    }

    // -------- Helper to build JSON --------
    static JSONObject makeResult(List<Edge> mst, int cost, int ops, double time) {
        JSONArray edgesArr = new JSONArray();
        for (Edge e : mst) {
            JSONObject obj = new JSONObject();
            obj.put("from", e.from);
            obj.put("to", e.to);
            obj.put("weight", e.weight);
            edgesArr.put(obj);
        }
        JSONObject result = new JSONObject();
        result.put("mst_edges", edgesArr);
        result.put("total_cost", cost);
        result.put("operations_count", ops);
        result.put("execution_time_ms", Math.round(time * 100.0) / 100.0);
        return result;
    }

    // -------- MAIN --------
    public static void main(String[] args) throws Exception {
        String inputPath = "src/main/resources/input_example.json";
        String outputPath = "src/main/resources/output_result.json";

        String content = Files.readString(Paths.get(inputPath));
        JSONObject input = new JSONObject(content);
        JSONArray graphs = input.getJSONArray("graphs");

        JSONArray results = new JSONArray();

        for (int i = 0; i < graphs.length(); i++) {
            JSONObject g = graphs.getJSONObject(i);
            int id = g.getInt("id");
            JSONArray nodesJSON = g.getJSONArray("nodes");
            JSONArray edgesJSON = g.getJSONArray("edges");

            List<String> nodes = new ArrayList<>();
            for (int j = 0; j < nodesJSON.length(); j++)
                nodes.add(nodesJSON.getString(j));

            List<Edge> edges = new ArrayList<>();
            for (int j = 0; j < edgesJSON.length(); j++) {
                JSONObject e = edgesJSON.getJSONObject(j);
                edges.add(new Edge(e.getString("from"), e.getString("to"), e.getInt("weight")));
            }

            JSONObject primRes = prim(nodes, edges);
            JSONObject kruskalRes = kruskal(nodes, edges);

            JSONObject result = new JSONObject();
            result.put("graph_id", id);

            JSONObject inputStats = new JSONObject();
            inputStats.put("vertices", nodes.size());
            inputStats.put("edges", edges.size());
            result.put("input_stats", inputStats);

            result.put("prim", primRes);
            result.put("kruskal", kruskalRes);
            results.put(result);
        }

        JSONObject output = new JSONObject();
        output.put("results", results);

        Files.writeString(Paths.get(outputPath), output.toString(2));
        System.out.println("✅ Results saved to " + outputPath);
    }
}
