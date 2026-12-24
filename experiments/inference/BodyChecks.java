import java.util.*;
import java.util.function.IntFunction;

/** Compares a cheap and a costly lambda body with quiet attribution. See README.md. */
class BodyChecks {
    static final int ENTRIES = 40;

    static final String MEMBERS = """
            static String leaf(int i) { return null; }
            static class F<T> {
                <U> F<U> then(Function<? super T, ? extends F<U>> f) { return null; }
                <U> F<U> map(Function<? super T, ? extends U> f) { return null; }
            }
            static F<String> f; static F<String> g(String s) { return null; }
            static <V> V gen(Callable<V> c) { return null; }
            static <V> V two(Callable<V> c) { return null; }
            static <V> V two(IntSupplier c) { return null; }
            static <V> V tw1(Function<String, V> c) { return null; }
            static <V> V tw1(ToIntFunction<String> c) { return null; }
            static String str(Function<String, String> c) { return null; }
            static String str(ToIntFunction<String> c) { return null; }
            static String one(Function<String, String> c) { return null; }
            static <A> String arg(Function<String, A> c) { return null; }
            static void print(Object o) { } static void print(String s) { } static void print(char[] s) { }
            static void print1(Object o) { }
            """;

    record Shape(String name, IntFunction<String> statement) { }

    /** Marks where the costly expression goes. */
    static final String X = "leaf(COST)";

    static String nest(int n, IntFunction<String> open, String close) {
        var b = new StringBuilder();
        for (int i = 0; i < n; i++) b.append(open.apply(i));
        return b + X + close.repeat(n);
    }

    static final List<Shape> SHAPES = List.of(
        new Shape("plain argument, String.valueOf(..)", n -> "String s = " + nest(n, i -> "String.valueOf((Object) ", ")") + ";"),
        new Shape("one(x -> ..)          implicit, one candidate, not generic", n -> "String s = " + nest(n, i -> "one(x" + i + " -> ", ")") + ";"),
        new Shape("arg(x -> ..)          implicit, generic in the result", n -> "String s = " + nest(n, i -> "arg(x" + i + " -> ", ")") + ";"),
        new Shape("f.map(x -> ..)        implicit, generic, chain inside", n -> "var s = " + nest(n, i -> "f.map(x" + i + " -> ", ")") + ";"),
        new Shape("f.map(x -> { return ..; })  the same with a block", n -> "var s = "
                + nest(n, i -> "f.map(x" + i + " -> { return ", "; })") + ";"),
        new Shape("gen(() -> ..)         no parameters, one candidate", n -> "String s = " + nest(n, i -> "gen(() -> ", ")") + ";"),
        new Shape("two(() -> ..)         no parameters, two candidates", n -> "String s = " + nest(n, i -> "two(() -> ", ")") + ";"),
        new Shape("two(() -> { return ..; })", n -> "String s = " + nest(n, i -> "two(() -> { return ", "; })") + ";"),
        new Shape("tw1((String x) -> ..) explicit, two candidates", n -> "String s = " + nest(n, i -> "tw1((String x" + i + ") -> ", ")") + ";"),
        new Shape("str((String x) -> ..) explicit, two candidates, not generic", n -> "String s = " + nest(n, i -> "str((String x" + i + ") -> ", ")") + ";"),
        new Shape("print1(f.map(x -> ..))  one print", n -> "print1(" + nest(n, i -> "f.map(x" + i + " -> ", ")") + ");"),
        new Shape("print(gen(() -> ..))  three prints", n -> "print(" + nest(n, i -> "gen(() -> ", ")") + ");"),
        new Shape("print(arg(x -> ..))   three prints, implicit", n -> "print(" + nest(n, i -> "arg(x" + i + " -> ", ")") + ");"),
        new Shape("one(x -> ..).nope()    implicit, with an error after the call", n -> "String s = " + nest(n, i -> "one(x" + i + " -> ", ")") + ".nope();"),
        new Shape("str(x -> ..)          implicit, two candidates: ambiguous", n -> "String s = " + nest(n, i -> "str(x" + i + " -> ", ")") + ";")
    );

    static String cost(int entries) {
        var b = new StringBuilder("Map.ofEntries(Map.entry(\"k\", List.of(\"v\"))");
        for (int i = 1; i < entries; i++) b.append(", Map.entry(\"k\", List.of(\"v\"))");
        return b + ").size()";
    }

    static String source(String statement, int entries) {
        return "import java.util.*; import java.util.function.*; import java.util.concurrent.*;\nclass T {\n" + MEMBERS
                + "void test() {\n" + statement.replace("COST", entries == 0 ? "1" : cost(entries)) + "\n}\n}\n";
    }

    public static void main(String[] args) throws Exception {
        int shape = Integer.parseInt(args[0]);
        int depth = Integer.parseInt(args[1]);
        String name = shape < 0 ? "bare control" : SHAPES.get(shape).name;
        String statement = shape < 0 ? "String s = " + X + ";" : SHAPES.get(shape).statement.apply(depth);
        System.out.printf("body depth=%d %s%n", depth, name);
        String cheap = source(statement, 0), expensive = source(statement, ENTRIES);
        for (int i = 0; i < 12; i++) Blowup.compile(source(statement, 6), false);
        double[] cheapMs = new double[5], expensiveMs = new double[5];
        for (int i = 0; i < cheapMs.length; i++) {
            int first = i % 2;
            for (int j = 0; j < 2; j++) {
                boolean heavy = j == first;
                long start = System.nanoTime();
                var diagnostics = Blowup.compile(heavy ? expensive : cheap, false);
                double duration = (System.nanoTime() - start) / 1e6;
                (heavy ? expensiveMs : cheapMs)[i] = duration;
                System.out.printf(Locale.ROOT, "  %s %.2f ms %s%n",
                        heavy ? "expensive" : "cheap", duration, Blowup.outcome(diagnostics));
                if (!Blowup.outcome(diagnostics).equals("OK")) System.exit(1);
            }
        }
        System.out.println("  cheap " + Blowup.stats(cheapMs));
        System.out.println("  expensive " + Blowup.stats(expensiveMs));
    }
}
