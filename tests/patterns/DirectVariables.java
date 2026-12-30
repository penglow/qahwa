import java.util.*;
import java.util.function.*;

// The variables of a pattern get the components right away. Rows share what they read, guards fail after some of
// the variables are set, accessors throw or look at the variables of the call around them, and lambdas keep theirs.
public class DirectVariables {
    record P(int a, Object b) { }
    record Q(P left, P right, long n) { }
    record Arr(int[] of, String name) { }
    record G<T>(T value, T other) { }
    record Loud(int a, int b) {
        static int reads;
        public int a() { reads++; return a; }
        public int b() { reads += 10; if (b == 13) throw new IllegalStateException("b"); return b; }
    }
    record Nest(int depth, Nest in) {
        public int depth() { return in == null ? depth : depth + sum(in); }
    }

    static int sum(Nest n) {
        return switch (n) { case Nest(int d, Nest in) when in == null -> d; case Nest(int d, var in) -> d * 10 + sum(in); };
    }

    static String rows(Object o) {
        return switch (o) {
            case P(int a, Object b) when a > 100 -> "big " + a + b;
            case P(int a, String b) when a > b.length() -> "text " + a + b;
            case P(var a, Integer b) -> "number " + (a + b);
            case P(int x, var y) -> "any " + x + y;
            case Q(P(int a, var b), P(int c, var d), long n) when n > a + c -> "sum " + a + b + c + d + n;
            case Q(var l, P(int c, String d), var n) -> l + " " + c + d + n;
            case Q(P l, var r, long n) -> "q " + l + r + n;
            case Loud(int a, int b) when a > b -> "a" + a;
            case Loud(var a, var b) -> "b" + b;
            default -> "none";
        };
    }

    static int arrays(Object o) {
        int total = 0;
        if (o instanceof Arr(int[] of, var name)) {
            for (int i = 0; i < of.length; i++) total += of[i];
            of = new int[] { 1, 2 };
            for (int i = 0; i < of.length; i++) total += of[i];
            total += name == null ? 1000 : name.length();
        }
        return total;
    }

    static <T extends Comparable<T>> T larger(G<T> g) {
        if (!(g instanceof G<T>(T x, T y))) return null;
        return x.compareTo(y) > 0 ? x : y;
    }

    enum E { X, Y }

    public static void main(String[] args) {
        Object[] all = { new P(101, 1), new P(5, "abc"), new P(2, "abc"), new P(3, 4), new P(3, null), new Q(new P(1, 2), new P(3, 4), 5),
            new Q(new P(1, 2), new P(3, "x"), 0), new Q(new P(1, 2), new P(3, 4), 0), new Q(null, new P(1, "s"), 9), new Q(new P(0, 0), null, 1),
            new Loud(2, 1), new Loud(1, 2), "other" };
        for (Object o : all) System.out.println(rows(o));
        System.out.println(Loud.reads);
        try {
            System.out.println(rows(new Loud(1, 13)));
        } catch (MatchException e) {
            System.out.println(e + " " + Loud.reads);
        }
        System.out.println(arrays(new Arr(new int[] { 5, 6 }, "xyz")) + " " + arrays(new Arr(new int[0], null)) + " " + arrays("no"));
        System.out.println(larger(new G<>("a", "b")) + larger(new G<>(7, 3)));
        System.out.println(sum(new Nest(1, new Nest(2, new Nest(3, null)))));
        List<Supplier<String>> kept = new ArrayList<>();
        for (Object o : all) if (o instanceof P(int a, var b) && a < 100) kept.add(() -> a + ":" + b);
        for (var s : kept) System.out.println(s.get());
        // A value in an array that is null, or not there, or of another class.
        E[] es = { E.Y, null };
        for (int i = 0; i < 3; i++) {
            try {
                switch (es[i]) { case X -> System.out.println("x"); case Y -> System.out.println("y"); }
            } catch (RuntimeException e) {
                System.out.println(e);
            }
        }
        P[] ps = { new P(1, null), null };
        for (P p : ps) {
            try {
                System.out.println(p.a() + ps[1].a);
            } catch (NullPointerException e) {
                System.out.println(e.getMessage());
            }
        }
        List raw = new ArrayList(List.of(1));
        List<String> texts = raw;
        try {
            System.out.println(texts.get(0).length());
        } catch (ClassCastException e) {
            System.out.println("cast");
        }
        texts.set(0, null);
        try {
            System.out.println(texts.get(0).length());
        } catch (NullPointerException e) {
            System.out.println(e.getMessage());
        }
    }
}
