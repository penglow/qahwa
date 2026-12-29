import java.util.*;
import java.util.function.*;

public class Corners {
    static final Object START = "start";
    static int length = START instanceof String s && !s.isEmpty() ? s.length() : -1;
    final int own = START instanceof String s ? s.length() * 2 : 0;
    final String name;

    Corners(Object o) {
        if (!(o instanceof String s)) throw new IllegalArgumentException("not a text: " + o);
        name = s + length;
    }

    // The first part decides, so the pattern is never tested, but the code that names its variable is still there.
    static int never(Object o) {
        if (false && o instanceof String s) return s.length();
        while (o == null && false && o instanceof String s) o = s;
        return true || !(o instanceof Integer n) ? 1 : n;
    }

    static int sum(Object[] all) {
        int sum = 0;
        for (Object o : all) {
            if (!(o instanceof int[] numbers)) continue;
            for (int i = 0; i < numbers.length; i++) sum += numbers[i];
            for (int round = 0; round < 2; round++)
                for (int x : numbers) sum += x;
        }
        return sum;
    }

    static List<Supplier<String>> captured(Object... all) {
        List<Supplier<String>> list = new ArrayList<>();
        for (Object o : all) {
            if (o instanceof String s) list.add(() -> s + "!");
            else if (o instanceof Integer n && n > 1) list.add(() -> "n" + (n + 1));
            else if (o instanceof final Runnable r) list.add(new Supplier<>() {
                public String get() {
                    r.run();
                    return "ran";
                }
            });
        }
        return list;
    }

    static int depth(Object o) {
        return o instanceof List<?> l && !l.isEmpty() && l.get(0) instanceof Object first ? 1 + depth(first) : 0;
    }

    static <T extends Comparable<T>> String generic(T a, Object b) {
        if (a instanceof String s && b instanceof Comparable<?> c) return s + c;
        return a instanceof Integer i ? "int " + (i + 1) : "other";
    }

    public static void main(String[] args) {
        System.out.println(length + " " + new Corners("x").own + " " + new Corners("x").name);
        try {
            new Corners(5);
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
        System.out.println(never("abc") + never(3) + never(null));
        System.out.println(sum(new Object[] { new int[] { 1, 2 }, "no", null, new int[0], new long[] { 9 }, new int[] { 5 } }));
        for (Supplier<String> s : captured("a", 1, 2, null, (Runnable) () -> System.out.println("run"), "b")) System.out.println(s.get());
        System.out.println(depth(List.of(List.of(List.of(1)))) + " " + depth("x"));
        System.out.println(generic("a", 4) + generic(5, 4) + generic('c', null) + generic("z", new int[0]));
        Object o = "swap";
        String text = switch (o.hashCode() & 1) {
            case 0 -> {
                if (!(o instanceof String s)) yield "none";
                yield s.toUpperCase();
            }
            default -> o instanceof String s && s.length() == 4 ? s : "other";
        };
        System.out.println(text);
        do {
            o = o instanceof String s ? s.length() : List.of(o);
        } while (!(o instanceof List<?> found));
        System.out.println(found);
        Predicate<Object> both = x -> x instanceof Number n && n.intValue() > 3 || x instanceof String s && s.length() > 3;
        System.out.println(both.test(4) + " " + both.test(3) + " " + both.test("four") + " " + both.test(null));
        if (o instanceof String s ^ o instanceof Integer) System.out.println("one");
        if (!(o instanceof String s)) {
            System.out.println("no text");
            return;
        }
        s = s + s;
        System.out.println(s);
    }
}
