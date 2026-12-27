import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Depth-first search over an adjacency map with a visited set. */
class GraphVisits {
    static Map<String, List<String>> graph = new HashMap<>();
    static Set<String> visited = new HashSet<>();
    static List<String> order = new ArrayList<>();

    static void add(String from, String... tos) {
        List<String> list = graph.computeIfAbsent(from, k -> new ArrayList<>());
        for (String to : tos) {
            list.add(to);
            graph.computeIfAbsent(to, k -> new ArrayList<>());
        }
    }

    static void dfs(String node) {
        if (!visited.add(node)) return;
        order.add(node);
        for (String next : graph.get(node)) dfs(next);
    }

    static List<String> start(String node) {
        visited.clear();
        order.clear();
        dfs(node);
        return new ArrayList<>(order);
    }

    public static void main(String[] args) {
        add("A", "B", "C");
        add("B", "D", "E");
        add("C", "F");
        add("D", "A");
        add("E", "F", "G");
        add("F", "H");
        add("H", "H");
        add("I", "J");
        add("Z");
        System.out.println("dfs A " + start("A") + " visited " + visited + " size " + visited.size());
        System.out.println("dfs A again " + start("A"));
        System.out.println("dfs D " + start("D"));
        System.out.println("dfs I " + start("I"));
        System.out.println("dfs Z " + start("Z") + " contains A " + visited.contains("A"));
        System.out.println("keys " + graph.keySet().size() + " " + graph.containsKey("J") + " " + graph.get("Z") + " " + graph.get("missing"));
        System.out.println("adj A " + graph.get("A") + " adj E " + graph.get("E") + " adj H " + graph.get("H"));

        Map<String, List<String>> friends = new HashMap<>();
        friends.computeIfAbsent("ann", k -> new ArrayList<>()).add("bob");
        friends.computeIfAbsent("ann", k -> new ArrayList<>()).add("cat");
        friends.computeIfAbsent("bob", k -> new ArrayList<>()).add("ann");
        Set<String> seen = new HashSet<>();
        List<String> queue = new ArrayList<>();
        queue.add("ann");
        for (int i = 0; i < queue.size(); i++) {
            String who = queue.get(i);
            if (!seen.add(who)) continue;
            for (String f : friends.getOrDefault(who, List.of())) if (!seen.contains(f)) queue.add(f);
        }
        System.out.println("reach " + queue + " " + seen.size() + " " + seen.contains("cat") + " " + seen.contains("dan"));
        System.out.println("friend map " + friends + " " + friends.keySet() + " " + friends.get("cat"));
    }
}
