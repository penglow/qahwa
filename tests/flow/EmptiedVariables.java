import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.function.Supplier;

// Variables that end inside a loop, after another loop: what they held must still be there for whoever else has it.
public class EmptiedVariables {
    record Pair(Object a, Object b) { }

    static List<Supplier<String>> kept = new ArrayList<>();

    static void captured() {
        for (int i = 0; i < 3; i++) {
            String text = "round " + i;
            int[] counts = new int[2];
            for (int k = 0; k < 4; k++) counts[k % 2] += k;
            kept.add(() -> text + " " + counts[0] + " " + counts[1]);
        }
        for (Supplier<String> s : kept) System.out.println(s.get());
    }

    static String ways(int n) {
        StringBuilder out = new StringBuilder();
        String before = null;
        outer:
        for (int i = 0; i < n; i++) {
            String a = "a" + i;
            String none = null;
            for (String s : new String[] {"x", "y", "z"}) {
                if (i == 1 && s.equals("y")) continue outer;
                if (i == 3 && s.equals("z")) break outer;
                if (i == 5) return out + a + s;
                none = s;
            }
            out.append(before).append(a).append(none).append(' ');
            before = a;
        }
        return out.append(before).toString();
    }

    static String result(int n) {
        String last = "";
        int i = 0;
        do {
            Object value = i % 2 == 0 ? (Object) ("t" + i) : (Object) i;
            last += switch (value) {
                case String s when s.length() > 1 -> {
                    String all = "";
                    for (char c : s.toCharArray()) all = c + all;
                    yield all;
                }
                case Integer number -> {
                    List<Integer> parts = new ArrayList<>();
                    while (parts.size() < number) parts.add(parts.size());
                    yield parts.toString();
                }
                default -> "?";
            };
            {
                long[] sums = {i, i};
                for (long x : sums) last += x;
            }
            {
                String fresh;
                if (i > 1) fresh = "late"; else fresh = "early";
                last += fresh;
            }
        } while (++i < n);
        return last;
    }

    static String tried() {
        String out = "";
        for (int i = 0; i < 4; i++) {
            Iterator<Integer> it = null;
            try {
                List<Integer> list = new LinkedList<>();
                for (int k = 0; k < i; k++) list.add(k);
                it = list.iterator();
                for (int k = 0; k < 2; k++) out += it.next();
                out += it.hasNext();
            } catch (java.util.NoSuchElementException e) {
                out += "!" + it.hasNext();
            } finally {
                out += it == null ? "null" : ";";
            }
        }
        return out;
    }

    static Pair nested(int n) {
        Pair chain = null;
        for (int i = 0; i < n; i++) {
            Pair mine = null;
            for (Pair p = new Pair(i, null); p != null; p = (Pair) p.b()) mine = new Pair(p.a(), mine);
            while (true) {
                Object held = mine;
                for (int k = 0; k < 2; k++) mine = new Pair(k, mine);
                if (held != null) break;
            }
            chain = new Pair(mine, chain);
        }
        return chain;
    }

    // Nobody but a variable of the round before has this array.
    static void missing() {
        for (int i = 0; i < 2; i++) {
            int[] a = i == 0 ? new int[] {1, 2} : null;
            int sum = 0;
            for (int x : a) sum += x;
            System.out.println(sum);
        }
    }

    public static void main(String[] args) {
        captured();
        System.out.println(ways(2));
        System.out.println(ways(4));
        System.out.println(ways(3));
        System.out.println(result(4));
        System.out.println(tried());
        System.out.println(nested(2));
        missing();
    }
}
