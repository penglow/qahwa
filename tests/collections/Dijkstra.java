import java.util.Map;
import java.util.PriorityQueue;
import java.util.TreeMap;

/** Shortest paths on a small fixed graph with a `PriorityQueue` and `TreeMap`. */
class Dijkstra {
    static class Step implements Comparable<Step> {
        final String place;
        final int cost;

        Step(String place, int cost) {
            this.place = place;
            this.cost = cost;
        }

        public int compareTo(Step other) {
            int byCost = Integer.compare(cost, other.cost);
            return byCost != 0 ? byCost : place.compareTo(other.place);
        }

        public String toString() {
            return place + "=" + cost;
        }
    }

    static void addEdge(TreeMap<String, TreeMap<String, Integer>> graph, String from, String to, int cost) {
        graph.computeIfAbsent(from, key -> new TreeMap<>()).put(to, cost);
        graph.computeIfAbsent(to, key -> new TreeMap<>());
    }

    public static void main(String[] args) {
        TreeMap<String, TreeMap<String, Integer>> graph = new TreeMap<>();
        addEdge(graph, "A", "B", 4);
        addEdge(graph, "A", "C", 2);
        addEdge(graph, "B", "C", 1);
        addEdge(graph, "B", "D", 5);
        addEdge(graph, "C", "D", 8);
        addEdge(graph, "C", "E", 10);
        addEdge(graph, "D", "E", 2);
        addEdge(graph, "D", "F", 6);
        addEdge(graph, "E", "F", 3);
        System.out.println("graph " + graph);

        TreeMap<String, Integer> best = new TreeMap<>();
        TreeMap<String, String> from = new TreeMap<>();
        PriorityQueue<Step> queue = new PriorityQueue<>();
        best.put("A", 0);
        queue.offer(new Step("A", 0));
        while (!queue.isEmpty()) {
            Step step = queue.poll();
            if (step.cost > best.getOrDefault(step.place, Integer.MAX_VALUE)) continue;
            for (Map.Entry<String, Integer> edge : graph.get(step.place).entrySet()) {
                int next = step.cost + edge.getValue();
                if (next < best.getOrDefault(edge.getKey(), Integer.MAX_VALUE)) {
                    best.put(edge.getKey(), next);
                    from.put(edge.getKey(), step.place);
                    queue.offer(new Step(edge.getKey(), next));
                }
            }
        }
        System.out.println("best " + best);
        System.out.println("from " + from);
        for (String place : best.keySet()) {
            StringBuilder path = new StringBuilder(place);
            String at = place;
            while (from.containsKey(at)) {
                at = from.get(at);
                path.insert(0, at + "->");
            }
            System.out.println(place + " cost " + best.get(place) + " path " + path);
        }
        System.out.println("unreachable " + best.getOrDefault("Z", -1) + " queue " + queue.isEmpty());
    }
}
