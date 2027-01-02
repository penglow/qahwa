import java.util.TreeMap;

// The neighbours of a key, and keys that cannot be compared: at the first entry or at a later one.
public class TreeMapNear {
    record Picky(int n) implements Comparable<Picky> {
        public int compareTo(Picky o) {
            if (n == 50 && o.n > 30) throw new IllegalStateException("at " + o.n);
            return Integer.compare(n, o.n);
        }
    }
    static void run(String name, Runnable r) {
        try {
            r.run();
        } catch (RuntimeException e) {
            StringBuilder s = new StringBuilder(name + ": " + e);
            for (StackTraceElement x : e.getStackTrace()) if (x.getMethodName().equals("compare")) s.append("\n  " + x.getMethodName() + ":" + x.getLineNumber());
            System.out.println(s);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void main(String[] args) {
        for (TreeMap<Integer, String> m : new TreeMap[] {new TreeMap<Integer, String>(), new TreeMap<Integer, String>((a, b) -> b - a)}) {
            System.out.println(m.floorKey(1) + " " + m.higherKey(1));
            for (int i = 0; i < 40; i++) m.put(i * 7 % 41 * 2, "v" + i);
            StringBuilder s = new StringBuilder();
            for (int i = -2; i < 84; i += 1) s.append(m.floorKey(i)).append(' ').append(m.ceilingKey(i)).append(' ').append(m.lowerKey(i)).append(' ').append(m.higherKey(i)).append(i % 8 == 0 ? '\n' : ';');
            System.out.println(s);
            run("null", () -> System.out.println(m.floorKey(null)));
        }
        TreeMap raw = new TreeMap();
        System.out.println(raw.floorKey(null) + " " + raw.higherKey(new Object()));
        for (int i = 0; i < 40; i++) raw.put(new Picky(i), i);
        run("not comparable", () -> raw.floorKey(new Object()));
        run("another class", () -> raw.higherKey("text"));
        run("null key", () -> raw.lowerKey(null));
        run("later", () -> raw.ceilingKey(new Picky(50)));
        System.out.println(raw.floorKey(new Picky(90)) + " " + raw.higherKey(new Picky(7)));
        raw.clear();
        for (int i = 0; i < 40; i++) raw.put(new Picky(i + 51), i);
        run("first", () -> raw.floorKey(new Picky(50)));
    }
}
