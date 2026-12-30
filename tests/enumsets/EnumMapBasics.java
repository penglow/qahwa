import java.util.*;

class EnumMapBasics {
    enum Color { RED, GREEN, BLUE }

    static void show(String label, Object value) {
        System.out.println(label + ": " + value);
    }

    public static void main(String[] args) {
        EnumMap<Color, Integer> m = new EnumMap<>(Color.class);
        show("empty", m + " size=" + m.size() + " isEmpty=" + m.isEmpty());
        show("empty views", m.keySet() + " " + m.values() + " " + m.entrySet());
        show("put RED", m.put(Color.RED, 1));
        show("put GREEN", m.put(Color.GREEN, 2));
        show("put BLUE null", m.put(Color.BLUE, null));
        show("after puts", m + " size=" + m.size());
        show("put GREEN again", m.put(Color.GREEN, 20));
        show("after replace", m);
        show("get", m.get(Color.RED) + " " + m.get(Color.GREEN) + " " + m.get(Color.BLUE));
        show("get null key", m.get(null) + " " + m.containsKey(null) + " " + m.remove(null));
        show("contains", m.containsKey(Color.RED) + " " + m.containsKey(Color.BLUE) + " " + m.containsValue(20) + " " + m.containsValue(null) + " " + m.containsValue(99));
        show("getOrDefault", m.getOrDefault(Color.GREEN, 7) + " " + m.getOrDefault(Color.BLUE, 7) + " " + m.getOrDefault(null, 7));
        show("putIfAbsent", m.putIfAbsent(Color.RED, 5) + " " + m.putIfAbsent(Color.BLUE, 3) + " " + m);
        show("remove", m.remove(Color.RED) + " " + m.remove(Color.RED) + " " + m);
        show("remove pair", m.remove(Color.GREEN, 99) + " " + m.remove(Color.GREEN, 20) + " " + m);
        m.put(Color.RED, 1);
        m.put(Color.BLUE, 3);
        show("replace", m.replace(Color.RED, 10) + " " + m.replace(Color.GREEN, 9) + " " + m);
        show("replace pair", m.replace(Color.RED, 10, 11) + " " + m.replace(Color.RED, 10, 12) + " " + m);
        m.replaceAll((k, v) -> v + k.ordinal() * 100);
        show("replaceAll", m);
        m.replaceAll((k, v) -> v + 1);
        show("replaceAll again", m);
        show("computeIfAbsent", m.computeIfAbsent(Color.GREEN, k -> k.ordinal() + 30) + " " + m);
        show("computeIfAbsent present", m.computeIfAbsent(Color.GREEN, k -> 99) + " " + m);
        show("computeIfPresent", m.computeIfPresent(Color.GREEN, (k, v) -> v + 1) + " " + m);
        show("computeIfPresent missing", m.computeIfPresent(Color.BLUE, (k, v) -> 0) + " " + m);
        show("compute", m.compute(Color.BLUE, (k, v) -> v == null ? 7 : v + 7) + " " + m);
        show("compute null", m.compute(Color.BLUE, (k, v) -> null) + " " + m);
        show("merge", m.merge(Color.RED, 5, Integer::sum) + " " + m);
        show("merge new", m.merge(Color.BLUE, 4, Integer::sum) + " " + m);
        show("merge null", m.merge(Color.RED, 1, (a, b) -> null) + " " + m);
        m.clear();
        show("clear", m + " size=" + m.size() + " isEmpty=" + m.isEmpty());
        m.put(Color.BLUE, 3);
        m.put(Color.RED, 1);
        show("order", m);
        m.putAll(Map.of(Color.GREEN, 2));
        show("putAll", m);
        m.putAll(new EnumMap<>(Color.class));
        show("putAll empty", m);

        EnumMap<Color, Integer> copy = new EnumMap<>(m);
        show("copy", copy + " eq=" + copy.equals(m) + " same=" + (copy == m));
        copy.put(Color.RED, 100);
        show("copy independent", m + " " + copy);
        Map<Color, Integer> hash = new HashMap<>();
        hash.put(Color.RED, 100);
        hash.put(Color.GREEN, 2);
        hash.put(Color.BLUE, 3);
        show("equals", copy.equals(hash) + " " + hash.equals(copy) + " " + copy.equals("no") + " " + copy.equals(new HashMap<>()));
        show("hashCode agreement", (copy.hashCode() == new EnumMap<>(copy).hashCode()) + " " + (copy.entrySet().hashCode() == copy.entrySet().hashCode()));
        show("hashCode sum", copy.hashCode() == copy.entrySet().stream().mapToInt(Map.Entry::hashCode).sum());
        LinkedHashMap<Color, Integer> linked = new LinkedHashMap<>();
        linked.put(Color.GREEN, 2);
        linked.put(Color.RED, 1);
        linked.put(Color.BLUE, null);
        EnumMap<Color, Integer> fromMap = new EnumMap<>(linked);
        show("fromMap", fromMap);
        EnumMap<Color, Integer> fromMap2 = new EnumMap<>(Map.of(Color.GREEN, 5, Color.RED, 6));
        show("fromMap2", fromMap2);
        EnumMap<Color, Integer> cloned = copy.clone();
        show("clone", cloned + " eq=" + cloned.equals(copy) + " same=" + (cloned == copy));
        cloned.put(Color.GREEN, 55);
        show("clone independent", copy + " " + cloned);
        EnumMap<Color, Integer> withNull = new EnumMap<>(Color.class);
        withNull.put(Color.RED, null);
        EnumMap<Color, Integer> withNull2 = withNull.clone();
        show("null clone", withNull2 + " " + withNull2.containsKey(Color.RED) + " " + withNull2.get(Color.RED));
        StringBuilder sb = new StringBuilder();
        m.forEach((k, v) -> sb.append(k).append('=').append(v).append(';'));
        show("forEach", sb);
        EnumMap<Color, Integer> fromEnumMap = new EnumMap<>(copy);
        show("fromEnumMap", fromEnumMap);
    }
}
