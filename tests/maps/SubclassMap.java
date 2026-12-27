import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** Which `HashMap` methods call the overridable `put`, `get`, `remove` and `size`. */
class SubclassMap extends HashMap<String, Integer> {
    @Override public Integer put(String k, Integer v) {
        System.out.println("  put " + k + "=" + v);
        return super.put(k, v);
    }
    @Override public Integer get(Object k) {
        System.out.println("  get " + k);
        return super.get(k);
    }
    @Override public Integer remove(Object k) {
        System.out.println("  remove " + k);
        return super.remove(k);
    }
    @Override public int size() {
        System.out.println("  size");
        return super.size();
    }
    SubclassMap() { }
    SubclassMap(Map<String, Integer> m) {
        super(m);
        System.out.println("  ctor(Map) done");
    }

    static void step(String name, Runnable r) {
        System.out.println(name);
        r.run();
    }

    public static void main(String[] args) {
        SubclassMap m = new SubclassMap();
        step("put", () -> System.out.println("  -> " + m.put("a", 1)));
        step("put again", () -> System.out.println("  -> " + m.put("a", 2)));
        step("get", () -> System.out.println("  -> " + m.get("a")));
        step("get missing", () -> System.out.println("  -> " + m.get("zz")));
        step("size", () -> System.out.println("  -> " + m.size()));
        step("remove", () -> System.out.println("  -> " + m.remove("a")));
        step("remove missing", () -> System.out.println("  -> " + m.remove("zz")));

        Map<String, Integer> src = new HashMap<>();
        src.put("x", 10);
        src.put("y", 20);
        step("putAll", () -> m.putAll(src));
        step("putIfAbsent new", () -> System.out.println("  -> " + m.putIfAbsent("z", 30)));
        step("putIfAbsent old", () -> System.out.println("  -> " + m.putIfAbsent("x", 99)));
        step("remove(key,value)", () -> System.out.println("  -> " + m.remove("y", 20)));
        step("getOrDefault", () -> System.out.println("  -> " + m.getOrDefault("x", 0)));
        step("replace", () -> System.out.println("  -> " + m.replace("x", 11)));
        step("replace(k,old,new)", () -> System.out.println("  -> " + m.replace("x", 11, 12)));
        step("computeIfAbsent", () -> System.out.println("  -> " + m.computeIfAbsent("w", k -> 40)));
        step("computeIfPresent", () -> System.out.println("  -> " + m.computeIfPresent("x", (k, v) -> v + 1)));
        step("compute", () -> System.out.println("  -> " + m.compute("q", (k, v) -> 50)));
        step("merge", () -> System.out.println("  -> " + m.merge("x", 1, Integer::sum)));
        step("replaceAll", () -> m.replaceAll((k, v) -> v + 100));
        step("forEach", () -> {
            StringBuilder sb = new StringBuilder();
            m.forEach((k, v) -> sb.append(k).append(v).append(' '));
            System.out.println("  -> " + sb);
        });
        step("containsKey", () -> System.out.println("  -> " + m.containsKey("x")));
        step("containsValue", () -> System.out.println("  -> " + m.containsValue(112)));
        step("isEmpty", () -> System.out.println("  -> " + m.isEmpty()));
        step("equals", () -> System.out.println("  -> " + m.equals(new HashMap<>(src))));
        step("hashCode", () -> System.out.println("  -> " + m.hashCode()));
        step("toString", () -> System.out.println("  -> " + m));
        step("keySet", () -> System.out.println("  -> " + m.keySet()));
        step("values", () -> System.out.println("  -> " + m.values()));
        step("entrySet", () -> System.out.println("  -> " + m.entrySet()));
        step("keySet remove", () -> System.out.println("  -> " + m.keySet().remove("q")));
        step("values remove", () -> System.out.println("  -> " + m.values().remove(112)));
        step("entrySet setValue", () -> {
            for (Map.Entry<String, Integer> e : m.entrySet()) {
                e.setValue(e.getValue() + 1);
                break;
            }
            System.out.println("  -> " + m);
        });
        step("iterator remove", () -> {
            Iterator<Map.Entry<String, Integer>> it = m.entrySet().iterator();
            it.next();
            it.remove();
            System.out.println("  -> " + m);
        });

        step("new SubclassMap(Map)", () -> {
            SubclassMap n = new SubclassMap(src);
            System.out.println("  -> " + n.size());
        });
        step("clone", () -> {
            SubclassMap c = (SubclassMap) m.clone();
            System.out.println("  -> " + c.size());
        });
        step("clear", () -> m.clear());
        System.out.println("final " + m.size() + " " + m);
    }
}
