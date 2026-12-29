import java.util.*;
import java.util.function.*;
import java.util.stream.*;

// Changes a collection while a stream reads it: 36 kinds of collections and views, 7 changes, at every moment.
@SuppressWarnings("unchecked")
public class Changes {
    static <C extends Collection<Object>> C fill(C c, int from, int to) {
        for (int i = from; i <= to; i++) c.add(i);
        return c;
    }

    static Collection<Object> view;
    static Collection<Object> base;
    static Map<Object, Object> map;

    static void make(int kind, int n) {
        map = null;
        if (kind >= 21) {
            int which = (kind - 21) / 5;
            map = which == 0 ? new HashMap<>() : which == 1 ? new LinkedHashMap<>() : new TreeMap<>();
            for (int i = 1; i <= n; i++) map.put(i, "v" + i);
            Object v = switch ((kind - 21) % 5) {
                case 0 -> map.keySet();
                case 1 -> map.values();
                case 2 -> map.entrySet();
                case 3 -> map instanceof SequencedMap<Object, Object> m ? m.reversed().keySet() : map.keySet();
                default -> map instanceof SequencedMap<Object, Object> m ? m.sequencedValues() : map.values();
            };
            view = (Collection<Object>) v;
            return;
        }
        base = switch (kind) {
            case 0, 11, 12, 18 -> fill(new ArrayList<>(), 1, n);
            case 1 -> fill(new Vector<>(), 1, n);
            case 2, 14 -> fill(new LinkedList<>(), 1, n);
            case 3, 13 -> fill(new HashSet<>(), 1, n);
            case 4, 15 -> fill(new LinkedHashSet<>(), 1, n);
            case 5, 9, 10 -> fill(new TreeSet<>(), 1, n);
            case 6 -> fill(new PriorityQueue<>(), 1, n);
            case 7, 17 -> fill(new ArrayDeque<>(), 1, n);
            case 8, 20 -> fill(new ArrayList<>(), 0, n + 1);
            case 16 -> fill(new LinkedList<>(), 0, n + 1);
            default -> fill(new TreeSet<>((x, y) -> y.hashCode() - x.hashCode()), 1, n);
        };
        view = switch (kind) {
            case 8, 16 -> ((List<Object>) base).subList(1, n + 1);
            case 9 -> ((TreeSet<Object>) base).descendingSet();
            case 10 -> ((TreeSet<Object>) base).headSet(50);
            case 11, 14 -> ((List<Object>) base).reversed();
            case 12 -> Collections.unmodifiableList((List<Object>) base);
            case 13 -> Collections.unmodifiableSet((Set<Object>) base);
            case 15 -> ((LinkedHashSet<Object>) base).reversed();
            case 17 -> ((ArrayDeque<Object>) base).reversed();
            case 18 -> Collections.unmodifiableCollection(base);
            case 20 -> ((List<Object>) base).subList(0, n + 2).subList(1, n + 1);
            default -> base;
        };
    }

    static void add(int x) {
        if (map != null) map.put(x, "new");
        else base.add(x);
    }
    static void remove(Object x) {
        if (map != null) map.remove(x);
        else base.remove(x);
    }
    static void change(int what) {
        switch (what) {
            case 0 -> add(40);
            case 1 -> remove(1);
            case 2 -> remove(3);
            case 3 -> {
                if (map != null) map.clear();
                else base.clear();
            }
            case 4 -> {
                remove(1);
                add(40);
            }
            case 5 -> {
                if (map != null) map.put(1, "x");
                else if (base instanceof List<Object> l && !l.isEmpty()) l.set(0, "x");
            }
            default -> {
                for (int i = 0; i < 30; i++) add(60 + i);
            }
        }
    }

    static int seen;

    // When: -2 after stream(), -1 when the container is made, else while that element is seen.
    static String run(int what, int when, int end) {
        StringBuilder b = new StringBuilder();
        seen = 0;
        Consumer<Object> see = x -> {
            b.append(x).append(' ');
            if (seen++ == when) change(what);
        };
        Supplier<StringBuilder> maker = () -> {
            if (when == -1) change(what);
            return b;
        };
        try {
            Stream<Object> s = view.stream();
            if (when == -2) change(what);
            switch (end) {
                case 0 -> s.collect(maker, (x, y) -> see.accept(y), (x, y) -> { });
                case 1 -> s.limit(50).collect(maker, (x, y) -> see.accept(y), (x, y) -> { });
                case 2 -> {
                    Iterator<Object> it = s.iterator();
                    if (when == -1) change(what);
                    while (it.hasNext()) see.accept(it.next());
                }
                case 3 -> b.append(s.peek(see).anyMatch(x -> x.toString().contains("2")));
                case 4 -> b.append(Arrays.toString(s.peek(see).toArray(n -> {
                    b.append("room for ").append(n).append(": ");
                    if (when == -1) change(what);
                    return new Object[n];
                })));
                default -> b.append(Stream.concat(s, Stream.of("c")).map(x -> {
                    see.accept(x);
                    return x;
                }).sorted(Comparator.comparing(Object::toString)).count());
            }
            return b + "ok";
        } catch (RuntimeException e) {
            return b + e.getClass().getSimpleName();
        }
    }

    public static void main(String[] args) {
        for (int kind = 0; kind < 36; kind++)
            for (int n = 0; n < 4; n++)
                for (int what = 0; what < 7; what++)
                    for (int when = -2; when < n; when++)
                        for (int end = 0; end < 6; end++) {
                            make(kind, n);
                            System.out.println("kind " + kind + " size " + n + " change " + what + " at " + when + " end " + end + ": " + run(what, when, end));
                        }
    }
}
