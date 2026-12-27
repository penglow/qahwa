import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The methods of `Map` that compute, replace and iterate, with their null rules and call order. */
class Compute {
    public static void main(String[] args) {
        Map<String, Integer> m = new HashMap<>();
        m.put("a", 1);
        m.put("b", 2);
        m.put("n", null);
        System.out.println(m.getOrDefault("a", 9) + " " + m.getOrDefault("x", 9) + " " + m.getOrDefault("n", 9) + " " + m.getOrDefault(null, 7));
        System.out.println(m.putIfAbsent("a", 5) + " " + m.putIfAbsent("x", 5) + " " + m.putIfAbsent("n", 6) + " " + m.putIfAbsent("y", null) + " " + m);

        Map<String, Integer> c = new HashMap<>();
        c.put("a", 1);
        c.put("v", null);
        List<String> calls = new ArrayList<>();
        System.out.println(c.computeIfAbsent("a", k -> { calls.add("f1:" + k); return 9; }) + " " + calls);
        System.out.println(c.computeIfAbsent("v", k -> { calls.add("f2:" + k); return 5; }) + " " + c.get("v"));
        System.out.println(c.computeIfAbsent("b", k -> { calls.add("f3:" + k); return null; }) + " " + c.containsKey("b") + " " + c.size());
        System.out.println(c.computeIfAbsent("d", k -> { calls.add("f4:" + k); return 8; }) + " " + c + " " + calls);

        Map<String, Integer> p = new HashMap<>();
        p.put("a", 1);
        p.put("v", null);
        p.put("b", 2);
        System.out.println(p.computeIfPresent("a", (k, v) -> k.length() + v) + " " + p.get("a"));
        System.out.println(p.computeIfPresent("v", (k, v) -> 100) + " " + p.get("v"));
        System.out.println(p.computeIfPresent("missing", (k, v) -> 100) + " " + p.containsKey("missing"));
        System.out.println(p.computeIfPresent("b", (k, v) -> null) + " " + p.containsKey("b") + " " + p);

        Map<String, Integer> cm = new HashMap<>();
        cm.put("a", 1);
        cm.put("v", null);
        System.out.println(cm.compute("a", (k, v) -> v == null ? 50 : v + 10) + " " + cm.get("a"));
        System.out.println(cm.compute("v", (k, v) -> v == null ? 7 : 8) + " " + cm.get("v"));
        System.out.println(cm.compute("new", (k, v) -> v == null ? k.length() : 0) + " " + cm.get("new"));
        System.out.println(cm.compute("new", (k, v) -> null) + " " + cm.containsKey("new") + " " + cm);

        Map<String, Integer> mg = new HashMap<>();
        mg.put("a", 1);
        mg.put("v", null);
        System.out.println(mg.merge("a", 5, (x, y) -> x + y) + " " + mg.get("a"));
        System.out.println(mg.merge("x", 5, (x, y) -> x + y) + " " + mg.get("x"));
        System.out.println(mg.merge("v", 3, (x, y) -> x + y) + " " + mg.get("v"));
        System.out.println(mg.merge("a", 1, (x, y) -> null) + " " + mg.containsKey("a") + " " + mg);
        System.out.println(mg.merge("x", 9, (x, y) -> x * 10 + y) + " " + mg);

        Map<String, Integer> r = new HashMap<>();
        r.put("a", 1);
        r.put("b", 2);
        r.put("n", null);
        System.out.println(r.replace("a", 10) + " " + r.get("a") + " " + r.replace("zz", 10) + " " + r.replace("n", 3) + " " + r.get("n"));
        System.out.println(r.replace("a", 10, 11) + " " + r.replace("a", 11, 12) + " " + r.replace("zz", 1, 2) + " " + r.replace("n", 3, 4) + " " + r);
        r.replaceAll((k, v) -> v == null ? -1 : v * 2 + k.length());
        System.out.println(r);
        Map<String, Integer> toNull = new HashMap<>();
        toNull.put("a", 1);
        toNull.put("b", 2);
        toNull.replaceAll((k, v) -> k.equals("a") ? null : v);
        System.out.println(toNull + " " + toNull.containsKey("a") + " " + toNull.containsKey("b"));

        Map<String, Integer> f = new HashMap<>();
        f.put("one", 1);
        f.put("two", 2);
        f.put("three", 3);
        StringBuilder sb = new StringBuilder();
        f.forEach((k, v) -> sb.append(k).append('=').append(v).append(';'));
        System.out.println(sb);
        Map<String, Integer> nulls = new HashMap<>();
        nulls.put(null, null);
        nulls.put("a", 1);
        nulls.forEach((k, v) -> System.out.println("each " + k + " " + v));

        Map<String, Integer> nullKey = new HashMap<>();
        System.out.println(nullKey.computeIfAbsent(null, k -> 4) + " " + nullKey.merge(null, 6, Integer::sum) + " " + nullKey.get(null));
        System.out.println(nullKey.compute(null, (k, v) -> k == null ? v + 1 : 0) + " " + nullKey.get(null));
        System.out.println(nullKey.computeIfPresent(null, (k, v) -> v * 2) + " " + nullKey.get(null));
        System.out.println(nullKey.putIfAbsent(null, 100) + " " + nullKey.get(null));
    }
}
