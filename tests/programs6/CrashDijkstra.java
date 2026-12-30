import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.TreeMap;

public class CrashDijkstra {
    enum Zone {
        NORTH(1),
        CENTER(2),
        SOUTH(3);

        final int band;

        Zone(int band) {
            this.band = band;
        }
    }

    record Edge(String to, int minutes, Zone zone) {
        Edge {
            if (to == null || to.isBlank()) {
                throw new IllegalArgumentException("edge needs a target");
            }
            if (minutes <= 0) {
                throw new IllegalArgumentException("edge needs positive minutes");
            }
        }
    }

    record State(String node, int minutes) implements Comparable<State> {
        @Override
        public int compareTo(State other) {
            int byMinutes = Integer.compare(minutes, other.minutes);
            return byMinutes != 0 ? byMinutes : node.compareTo(other.node);
        }
    }

    record Route(String from, String to, List<String> path, int minutes) {
        String render() {
            return from + " to " + to + ": " + String.join(" -> ", path) + " (" + minutes + " min)";
        }
    }

    static class Network {
        final Map<String, List<Edge>> roads = new TreeMap<>();

        void add(String from, String to, int minutes, Zone zone) {
            roads.computeIfAbsent(from, key -> new ArrayList<>()).add(new Edge(to, minutes, zone));
            roads.computeIfAbsent(to, key -> new ArrayList<>());
        }

        Route route(String from, String to) {
            Map<String, Integer> dist = new TreeMap<>();
            Map<String, String> prev = new HashMap<>();
            PriorityQueue<State> queue = new PriorityQueue<>();
            for (String node : roads.keySet()) {
                dist.put(node, Integer.MAX_VALUE);
            }
            if (!dist.containsKey(from)) {
                throw new IllegalArgumentException("unknown start " + from);
            }
            dist.put(from, 0);
            queue.add(new State(from, 0));
            while (!queue.isEmpty()) {
                State current = queue.poll();
                if (current.minutes() != dist.get(current.node())) {
                    continue;
                }
                for (Edge edge : roads.get(current.node())) {
                    int candidate = current.minutes() + edge.minutes();
                    if (candidate < dist.get(edge.to())) {
                        dist.put(edge.to(), candidate);
                        prev.put(edge.to(), current.node());
                        queue.add(new State(edge.to(), candidate));
                    }
                }
            }
            Integer best = dist.get(to);
            if (best == null || best == Integer.MAX_VALUE) {
                throw new NoPathException("no path from " + from + " to " + to);
            }
            List<String> path = new ArrayList<>();
            String cursor = to;
            while (cursor != null) {
                path.add(cursor);
                cursor = prev.get(cursor);
            }
            Collections.reverse(path);
            return new Route(from, to, path, best);
        }

        Map<String, Integer> minutesByNode(String from) {
            Map<String, Integer> result = new TreeMap<>();
            for (String node : roads.keySet()) {
                try {
                    result.put(node, route(from, node).minutes());
                } catch (NoPathException e) {
                    result.put(node, -1);
                }
            }
            return result;
        }
    }

    static class NoPathException extends RuntimeException {
        NoPathException(String message) {
            super(message);
        }
    }

    public static void main(String[] args) {
        Network network = new Network();
        network.add("A", "B", 6, Zone.NORTH);
        network.add("A", "C", 2, Zone.NORTH);
        network.add("B", "C", 3, Zone.CENTER);
        network.add("B", "D", 5, Zone.CENTER);
        network.add("C", "D", 9, Zone.SOUTH);
        network.add("D", "E", 4, Zone.SOUTH);
        network.add("X", "Y", 7, Zone.NORTH);
        System.out.println("network nodes: " + network.roads.keySet());
        System.out.println("zones: " + List.of(Zone.values()));
        for (String target : List.of("B", "C", "D", "E")) {
            Route route = network.route("A", target);
            if (route instanceof Route(var from, var to, var path, var minutes) && minutes > 0) {
                System.out.println("  " + route.render());
            }
        }
        System.out.println("minutes from A: " + network.minutesByNode("A"));
        System.out.println("from X: " + network.minutesByNode("X"));
        try {
            network.route("A", "Q");
        } catch (IllegalArgumentException e) {
            System.out.println("unknown target: " + e.getMessage());
        }
        System.out.println("asking for the town hall route");
        Route missing = network.route("A", "Q");
        System.out.println("never printed: " + missing);
    }
}
