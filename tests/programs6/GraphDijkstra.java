import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.TreeMap;

public class GraphDijkstra {
    record Edge(String to, int weight) {
        Edge {
            if (to == null || to.isBlank()) {
                throw new IllegalArgumentException("edge needs a target");
            }
            if (weight <= 0) {
                throw new IllegalArgumentException("edge weight must be positive");
            }
        }
    }

    record State(String node, int dist) implements Comparable<State> {
        @Override
        public int compareTo(State other) {
            int byDist = Integer.compare(dist, other.dist);
            return byDist != 0 ? byDist : node.compareTo(other.node);
        }

        @Override
        public String toString() {
            return node + "(" + dist + ")";
        }
    }

    record Result(String target, List<String> path, int cost) {
        boolean reachable() {
            return cost >= 0;
        }
    }

    static class Graph {
        final Map<String, List<Edge>> outgoing = new TreeMap<>();

        void addEdge(String from, String to, int weight) {
            outgoing.computeIfAbsent(from, key -> new ArrayList<>()).add(new Edge(to, weight));
            outgoing.computeIfAbsent(to, key -> new ArrayList<>());
        }

        Map<String, Integer> distances(String source) {
            Map<String, Integer> dist = new TreeMap<>();
            Map<String, State> done = new HashMap<>();
            PriorityQueue<State> queue = new PriorityQueue<>();
            for (String node : outgoing.keySet()) {
                dist.put(node, Integer.MAX_VALUE);
            }
            if (!dist.containsKey(source)) {
                return dist;
            }
            dist.put(source, 0);
            queue.add(new State(source, 0));
            while (!queue.isEmpty()) {
                State current = queue.poll();
                if (done.containsKey(current.node())) {
                    continue;
                }
                done.put(current.node(), current);
                for (Edge edge : outgoing.get(current.node())) {
                    int candidate = current.dist() + edge.weight();
                    if (candidate < dist.get(edge.to())) {
                        dist.put(edge.to(), candidate);
                        queue.add(new State(edge.to(), candidate));
                    }
                }
            }
            return dist;
        }

        Result route(String source, String target) {
            Map<String, Integer> dist = new TreeMap<>();
            Map<String, String> prev = new HashMap<>();
            PriorityQueue<State> queue = new PriorityQueue<>();
            for (String node : outgoing.keySet()) {
                dist.put(node, Integer.MAX_VALUE);
            }
            if (!dist.containsKey(source) || !dist.containsKey(target)) {
                return new Result(target, List.of(), -1);
            }
            dist.put(source, 0);
            queue.add(new State(source, 0));
            while (!queue.isEmpty()) {
                State current = queue.poll();
                if (current.dist() != dist.get(current.node())) {
                    continue;
                }
                if (current.node().equals(target)) {
                    break;
                }
                for (Edge edge : outgoing.get(current.node())) {
                    int candidate = current.dist() + edge.weight();
                    if (candidate < dist.get(edge.to())) {
                        dist.put(edge.to(), candidate);
                        prev.put(edge.to(), current.node());
                        queue.add(new State(edge.to(), candidate));
                    }
                }
            }
            if (dist.get(target) == Integer.MAX_VALUE) {
                return new Result(target, List.of(), -1);
            }
            List<String> path = new ArrayList<>();
            String cursor = target;
            while (cursor != null) {
                path.add(cursor);
                cursor = prev.get(cursor);
            }
            Collections.reverse(path);
            return new Result(target, path, dist.get(target));
        }
    }

    public static void main(String[] args) {
        Graph graph = new Graph();
        String[][] links = {
                {"A", "B", "4"}, {"A", "C", "2"}, {"B", "C", "1"}, {"B", "D", "5"},
                {"C", "D", "8"}, {"C", "E", "10"}, {"D", "E", "2"}, {"D", "F", "6"},
                {"E", "F", "3"}, {"F", "G", "1"}, {"E", "G", "7"}, {"H", "I", "1"},
                {"G", "H", "4"}};
        for (String[] link : links) {
            graph.addEdge(link[0], link[1], Integer.parseInt(link[2]));
        }
        try {
            graph.addEdge("A", "Z", 0);
        } catch (IllegalArgumentException e) {
            System.out.println("bad edge: " + e.getMessage());
        }
        String source = "A";
        Map<String, Integer> dist = graph.distances(source);
        System.out.println("graph nodes: " + graph.outgoing.keySet());
        System.out.println("edge counts: " + graph.outgoing.entrySet().stream()
                .filter(e -> !e.getValue().isEmpty())
                .map(e -> e.getKey() + "=" + e.getValue().size())
                .toList());
        System.out.println();
        System.out.printf("%-6s %-8s %s%n", "node", "cost", "path");
        for (String node : dist.keySet()) {
            Result result = graph.route(source, node);
            if (result instanceof Result(var target, var path, var cost) && cost >= 0) {
                System.out.printf("%-6s %-8d %s%n", target, cost, String.join(" -> ", path));
            } else {
                System.out.printf("%-6s %-8s %s%n", node, "unreach", "-");
            }
        }
        System.out.println("distances: " + dist);
        Optional<Map.Entry<String, Integer>> farthest = dist.entrySet().stream()
                .filter(e -> e.getValue() != Integer.MAX_VALUE)
                .max(Map.Entry.comparingByValue());
        System.out.println("farthest reachable: " + farthest.map(e -> e.getKey() + "@" + e.getValue()).orElse("none"));
        Result missing = graph.route("A", "Z");
        System.out.println("route to Z: reachable=" + missing.reachable() + ", path=" + missing.path());
        Result unknown = graph.route("Q", "A");
        System.out.println("route from Q: reachable=" + unknown.reachable() + ", cost=" + unknown.cost());
        long reachable = dist.values().stream().filter(v -> v != Integer.MAX_VALUE).count();
        System.out.println("reachable count: " + reachable + " of " + dist.size());
        System.out.println("state ordering: " + new State("A", 4).compareTo(new State("B", 4)));
    }
}
