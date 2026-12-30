import java.util.*;

class EnumMapViews {
    enum Color { RED, GREEN, BLUE, WHITE }
    enum Shape { CIRCLE, SQUARE }

    static void show(String label, Object value) {
        System.out.println(label + ": " + value);
    }

    public static void main(String[] args) {
        EnumMap<Color, String> m = new EnumMap<>(Color.class);
        m.put(Color.BLUE, "b");
        m.put(Color.RED, null);
        m.put(Color.WHITE, "w");
        System.out.println("map " + m);
        System.out.println("keys " + m.keySet() + " size " + m.keySet().size());
        System.out.println("values " + m.values() + " size " + m.values().size());
        System.out.println("entries " + m.entrySet() + " size " + m.entrySet().size());
        for (Color c : m.keySet()) System.out.print("k:" + c + " ");
        System.out.println();
        for (String v : m.values()) System.out.print("v:" + v + " ");
        System.out.println();
        for (Map.Entry<Color, String> e : m.entrySet()) System.out.print("e:" + e + " ");
        System.out.println();

        show("keySet contains", m.keySet().contains(Color.RED) + " " + m.keySet().contains(null) + " " + m.keySet().contains(Shape.CIRCLE));
        show("keySet remove null/other", m.keySet().remove(null) + " " + m.keySet().remove(Shape.CIRCLE) + " " + m);
        show("keySet remove", m.keySet().remove(Color.BLUE) + " " + m);
        m.put(Color.BLUE, "b");
        show("values contains/remove", m.values().contains(null) + " " + m.values().contains("w") + " " + m.values().remove("w") + " " + m);
        show("values remove null", m.values().remove(null) + " " + m);
        m.put(Color.RED, null);
        m.put(Color.WHITE, "w");
        show("entry contains", m.entrySet().contains(new AbstractMap.SimpleEntry<>(Color.BLUE, "b"))
                + " " + m.entrySet().contains(new AbstractMap.SimpleEntry<>(Color.BLUE, "z"))
                + " " + m.entrySet().contains(new AbstractMap.SimpleEntry<>(Color.RED, null))
                + " " + m.entrySet().contains(new AbstractMap.SimpleEntry<Object, Object>(Shape.CIRCLE, "b"))
                + " " + m.entrySet().contains(new AbstractMap.SimpleEntry<Object, Object>(null, null))
                + " " + m.entrySet().contains("no"));
        show("entry remove", m.entrySet().remove(new AbstractMap.SimpleEntry<>(Color.BLUE, "z"))
                + " " + m.entrySet().remove(new AbstractMap.SimpleEntry<>(Color.BLUE, "b")) + " " + m);
        m.put(Color.BLUE, "b");
        Map.Entry<Color, String> entry = m.entrySet().iterator().next();
        show("entry", entry + " key=" + entry.getKey() + " value=" + entry.getValue());
        show("entry setValue", entry.setValue("red2") + " " + m + " entry=" + entry);
        m.put(Color.RED, "changed");
        show("live entry", entry + " value=" + entry.getValue());
        show("entry equals", entry.equals(new AbstractMap.SimpleEntry<>(Color.RED, "changed"))
                + " " + entry.equals(new AbstractMap.SimpleEntry<>(Color.RED, "x"))
                + " " + entry.equals(null) + " " + entry.equals("x"));
        Map.Entry<Color, String> other = new AbstractMap.SimpleEntry<>(Color.RED, "changed");
        show("entry hash", entry.hashCode() == other.hashCode());

        EnumMap<Color, Integer> sorted = new EnumMap<>(Color.class);
        for (Color c : Color.values()) sorted.put(c, c.ordinal());
        List<Color> keys = new ArrayList<>();
        Iterator<Color> ki = sorted.keySet().iterator();
        ki.next();
        ki.remove();
        while (ki.hasNext()) keys.add(ki.next());
        show("key iterator remove", keys + " " + sorted);
        List<Map.Entry<Color, Integer>> entries = new ArrayList<>();
        Iterator<Map.Entry<Color, Integer>> ei = sorted.entrySet().iterator();
        Map.Entry<Color, Integer> first = ei.next();
        first.setValue(42);
        ei.remove();
        while (ei.hasNext()) entries.add(ei.next());
        show("entry iterator", entries + " " + sorted);
        Iterator<Integer> vi = sorted.values().iterator();
        vi.next();
        vi.remove();
        show("value iterator remove", sorted);

        show("toArray keys", Arrays.toString(sorted.keySet().toArray()));
        show("toArray typed", Arrays.toString(sorted.keySet().toArray(new Color[0])));
        show("toArray values", Arrays.toString(sorted.values().toArray()));
        show("toArray entries", Arrays.toString(sorted.entrySet().toArray()));
        show("toArray big", Arrays.toString(sorted.keySet().toArray(new Color[10])).length() + " " + sorted.keySet().toArray(new Color[10])[2]);
        show("toArray small", Arrays.toString(sorted.entrySet().toArray(new Map.Entry[0])));

        EnumMap<Color, Integer> temp = new EnumMap<>(sorted);
        show("removeIf values", temp.values().removeIf(v -> v % 2 == 0) + " " + temp);
        temp = new EnumMap<>(sorted);
        show("removeAll keys", temp.keySet().removeAll(Arrays.asList(Color.RED, Color.GREEN)) + " " + temp);
        temp = new EnumMap<>(sorted);
        show("retainAll keys", temp.keySet().retainAll(Arrays.asList(Color.BLUE, Color.WHITE)) + " " + temp);
        temp = new EnumMap<>(sorted);
        show("containsAll", temp.keySet().containsAll(Arrays.asList(Color.RED, Color.WHITE)) + " " + temp.values().containsAll(Arrays.asList(0, 3)));
        temp = new EnumMap<>(sorted);
        temp.keySet().clear();
        show("keySet clear", temp);
        temp = new EnumMap<>(sorted);
        temp.values().clear();
        show("values clear", temp);
        temp = new EnumMap<>(sorted);
        temp.entrySet().clear();
        show("entrySet clear", temp);
        temp = new EnumMap<>(sorted);
        show("forEach values", temp.values().stream().mapToInt(x -> x).sum() + " " + temp.entrySet().stream().count());

        EnumMap<Color, Integer> empty = new EnumMap<>(Color.class);
        show("empty arrays", Arrays.toString(empty.keySet().toArray()) + Arrays.toString(empty.values().toArray()) + Arrays.toString(empty.entrySet().toArray()));
        EnumMap<Color, Integer> one = new EnumMap<>(Color.class);
        one.put(Color.GREEN, null);
        show("null marker views", one + " " + one.keySet() + " " + one.values() + " " + one.entrySet()
                + " " + one.values().contains(null) + " " + one.containsValue(null) + " " + one.values().remove(null) + " " + one);
    }
}
