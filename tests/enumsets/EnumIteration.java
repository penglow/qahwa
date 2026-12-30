import java.util.*;

class EnumIteration {
    enum Color { A, B, C, D }

    static void show(String label, Runnable r) {
        try {
            r.run();
            System.out.println(label + ": ok");
        } catch (RuntimeException e) {
            System.out.println(label + ": " + e.getClass().getName() + " / " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        EnumMap<Color, Integer> m = new EnumMap<>(Color.class);
        for (Color c : Color.values()) m.put(c, c.ordinal() + 1);
        System.out.println("start " + m);
        List<Color> seen = new ArrayList<>();
        Iterator<Color> ki = m.keySet().iterator();
        while (ki.hasNext()) {
            Color c = ki.next();
            seen.add(c);
            if (c == Color.A) {
                m.remove(Color.B);
                m.put(Color.D, 40);
                m.put(Color.A, 10);
            }
        }
        System.out.println("key change " + seen + " " + m);

        m.clear();
        for (Color c : Color.values()) m.put(c, c.ordinal() + 1);
        Iterator<Map.Entry<Color, Integer>> ei = m.entrySet().iterator();
        Map.Entry<Color, Integer> first = ei.next();
        ei.remove();
        m.put(Color.C, 30);
        Map.Entry<Color, Integer> second = ei.next();
        second.setValue(22);
        List<String> entries = new ArrayList<>();
        entries.add(second.getKey() + "=" + second.getValue());
        while (ei.hasNext()) entries.add(ei.next().toString());
        entries.add(second.getKey() + "=" + second.getValue());
        System.out.println("entry change " + entries + " " + m);

        m.clear();
        for (Color c : Color.values()) m.put(c, c.ordinal() + 1);
        List<Integer> vals = new ArrayList<>();
        Iterator<Integer> vi = m.values().iterator();
        while (vi.hasNext()) {
            Integer v = vi.next();
            vals.add(v);
            if (v == 1) {
                m.put(Color.A, 9);
                m.remove(Color.C);
            }
        }
        System.out.println("value change " + vals + " " + m);

        m.clear();
        for (Color c : Color.values()) m.put(c, c.ordinal() + 1);
        List<Color> afterClear = new ArrayList<>();
        Iterator<Color> ci = m.keySet().iterator();
        Color firstKey = ci.next();
        m.clear();
        while (ci.hasNext()) afterClear.add(ci.next());
        System.out.println("clear during " + firstKey + " " + afterClear + " " + m);

        m.clear();
        m.put(Color.A, 1);
        m.put(Color.B, 2);
        Iterator<Map.Entry<Color, Integer>> ex = m.entrySet().iterator();
        show("remove before next", () -> ex.remove());
        ex.next();
        ex.remove();
        show("remove twice", () -> ex.remove());
        show("next after end", () -> { while (ex.hasNext()) ex.next(); ex.next(); });
        show("next after remove end", () -> { Iterator<Color> i2 = m.keySet().iterator(); i2.next(); i2.remove(); i2.next(); });

        EnumMap<Color, Integer> live = new EnumMap<>(Color.class);
        live.put(Color.A, 1);
        live.put(Color.B, 2);
        Iterator<Map.Entry<Color, Integer>> li = live.entrySet().iterator();
        Map.Entry<Color, Integer> liveEntry = li.next();
        live.put(Color.A, 5);
        System.out.println("live entry " + liveEntry + " " + liveEntry.getValue());
        liveEntry.setValue(9);
        System.out.println("live set " + live + " " + liveEntry);
        Map.Entry<Color, Integer> removedEntry = li.next();
        live.remove(Color.B);
        System.out.println("removed entry " + removedEntry + " " + removedEntry.getValue());
        liveEntry.setValue(11);
        System.out.println("after live set " + live);

        EnumSet<Color> s = EnumSet.allOf(Color.class);
        List<Color> visited = new ArrayList<>();
        Iterator<Color> si = s.iterator();
        while (si.hasNext()) {
            Color c = si.next();
            visited.add(c);
            if (c == Color.A) {
                si.remove();
                s.add(Color.A);
                s.remove(Color.D);
            }
        }
        System.out.println("set change " + visited + " " + s);

        s = EnumSet.of(Color.A, Color.C);
        visited.clear();
        si = s.iterator();
        while (si.hasNext()) {
            Color c = si.next();
            visited.add(c);
            if (c == Color.A) s.add(Color.B);
        }
        System.out.println("set add middle " + visited + " " + s);

        s = EnumSet.allOf(Color.class);
        visited.clear();
        si = s.iterator();
        Color one = si.next();
        s.clear();
        while (si.hasNext()) visited.add(si.next());
        System.out.println("set clear during " + one + " " + visited + " " + s);

        show("set remove before", () -> { Iterator<Color> i = EnumSet.of(Color.A, Color.B).iterator(); i.remove(); });
        show("set remove twice", () -> { Iterator<Color> i = EnumSet.of(Color.A, Color.B).iterator(); i.next(); i.remove(); i.remove(); });
        show("set next after end", () -> { Iterator<Color> i = EnumSet.of(Color.A, Color.B).iterator(); while (i.hasNext()) i.next(); i.next(); });

        EnumMap<Color, Integer> rm = new EnumMap<>(Color.class);
        for (Color c : Color.values()) rm.put(c, c.ordinal());
        System.out.println("map removeIf " + rm.entrySet().removeIf(e -> e.getValue() % 2 == 0) + " " + rm);
        EnumSet<Color> rs = EnumSet.allOf(Color.class);
        System.out.println("set removeIf " + rs.removeIf(c -> c.ordinal() % 2 == 1) + " " + rs);
    }
}
