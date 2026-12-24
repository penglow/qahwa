import java.net.URI;
import java.util.*;
import java.util.function.IntFunction;
import javax.tools.*;

/** Measures one source size per process. See README.md for the bounded matrix. */
class Blowup {
    record Family(String name, int warmupSize, IntFunction<String> source) { }

    static final String FUTURE = """
            static class F<T> { <U> F<U> then(java.util.function.Function<? super T, ? extends F<U>> f) { return null; } }
            """;

    static String wrap(String members, String body) {
        String leaf = members.contains(" leaf(int") ? "" : "static String leaf(int i) { return null; }\n";
        return "import java.util.*; import java.util.function.*; import java.util.concurrent.*;\nclass T {\n"
                + leaf + "static String other(int i) { return null; }\n" + members + "\nvoid test() {\n" + body + "\n}\n}\n";
    }

    static String nest(int n, String open, String inner, String close) {
        return open.repeat(n) + inner + close.repeat(n);
    }

    static final List<Family> FAMILIES = List.of(
        new Family("generic", 2,
            n -> wrap("static <A> A id(A a) { return a; }", "String s = " + nest(n, "id(", "leaf(0)", ")") + ";")),
        new Family("map-put", 2,
            n -> wrap("static <K, V> Map<K, V> x(Map<K, V> m, K k, V v) { return m; } static Map<Integer, String> leaf(int i) { return null; }",
                "Map<Integer, String> s = " + nest(n, "x(", "leaf(0)", ", 1, other(0))") + ";")),
        new Family("diamond", 1,
            n -> wrap("static class C<U> { C() { } C(C<U> o) { } C(U u) { } } static <U> C<U> m(C<U> c) { return c; }",
                "C<String> s = " + nest(n, "m(new C<>(", "leaf(0)", "))") + ";")),
        new Family("list-entry", 10,
            n -> {
                var b = new StringBuilder("var s = Map.ofEntries(Map.entry(\"k\", List.of(leaf(0)))");
                for (int i = 1; i < n; i++) b.append(", Map.entry(\"k\", List.of(\"v\"))");
                return wrap("", b + ");");
            }),
        new Family("implicit", 1,
            n -> {
                var b = new StringBuilder();
                for (int i = 0; i < n; i++) b.append("f.then(x" + i + " -> ");
                return wrap(FUTURE + "static F<String> f; static F<String> g(String s) { return null; }",
                    "F<String> s = " + b + "g(leaf(0))" + ")".repeat(n) + ";");
            }),
        new Family("implicit-2", 1,
            n -> {
                var b = new StringBuilder();
                for (int i = 0; i < n; i++) b.append("then(f, x" + i + " -> ");
                return wrap(FUTURE + "static F<String> f; static F<String> g(String s) { return null; }"
                    + "static <A, B> F<B> then(F<A> a, Function<? super A, ? extends F<B>> f) { return null; }"
                    + "static <A, B> F<B> then(List<A> a, Function<? super A, ? extends F<B>> f) { return null; }",
                    "F<String> s = " + b + "g(leaf(0))" + ")".repeat(n) + ";");
            }),
        new Family("no-params", 1,
            n -> wrap("static <V> V call(Callable<V> c) { return null; }",
                "String s = " + nest(n, "call(() -> ", "leaf(0)", ")") + ";")),
        new Family("no-params-2", 1,
            n -> wrap("static <V> V call(Callable<V> c) { return null; } static <V> V call(IntSupplier c) { return null; }",
                "String s = " + nest(n, "call(() -> ", "leaf(0)", ")") + ";")),
        new Family("explicit-2", 1,
            n -> {
                var b = new StringBuilder();
                for (int i = 0; i < n; i++) b.append("call((String x" + i + ") -> ");
                return wrap("static <V> V call(Function<String, V> c) { return null; } static <V> V call(ToIntFunction<String> c) { return null; }",
                    "String s = " + b + "leaf(0)" + ")".repeat(n) + ";");
            }),
        new Family("block-2", 1,
            n -> wrap("static <V> V call(Callable<V> c) { return null; } static <V> V call(IntSupplier c) { return null; }",
                "String s = " + nest(n, "call(() -> { return ", "leaf(0)", "; })") + ";")),
        new Family("lub", 1,
            n -> {
                var m = new StringBuilder();
                var a = new StringJoiner(", ");
                var b = new StringJoiner(", ");
                for (int i = 0; i < n; i++) {
                    m.append("interface I" + i + "<X, W extends I" + i + "<?, W>> { }\n");
                    a.add("I" + i + "<X, A<?>>");
                    b.add("I" + i + "<Y, B<X, ?>>");
                }
                return wrap(m + "static class A<X> implements " + a + " { }\nstatic class B<X, Y> implements " + b + " { }",
                    "leaf(0); var s = Arrays.asList(new A<String>(), new B<Integer, String>());");
            })
    );

    static class Source extends SimpleJavaFileObject {
        final String text;
        Source(String text) { super(URI.create("string:///T.java"), Kind.SOURCE); this.text = text; }
        @Override public CharSequence getCharContent(boolean ignore) { return text; }
    }

    static final JavaCompiler JAVAC = ToolProvider.getSystemJavaCompiler();
    static final StandardJavaFileManager FILES = JAVAC.getStandardFileManager(null, null, null);

    /** Returns the notes and errors of one compilation, up to and including flow analysis. */
    static List<Diagnostic<? extends JavaFileObject>> compile(String source, boolean verbose) throws Exception {
        var out = new DiagnosticCollector<JavaFileObject>();
        var options = new ArrayList<>(List.of("-XDrawDiagnostics", "-proc:none", "-implicit:none"));
        if (verbose) options.add("-XDdebug.verboseResolution=all");
        var task = (com.sun.source.util.JavacTask) JAVAC.getTask(null, FILES, out, options, null, List.of(new Source(source)));
        task.analyze();
        return out.getDiagnostics();
    }

    static String outcome(List<Diagnostic<? extends JavaFileObject>> diagnostics) {
        return diagnostics.stream().filter(d -> d.getKind() == Diagnostic.Kind.ERROR)
                .map(Diagnostic::getCode).findFirst().orElse("OK");
    }

    static int LIMIT_MS = 2_000;

    static <T> T limited(String phase, java.util.concurrent.Callable<T> work) throws Exception {
        var result = new java.util.concurrent.FutureTask<>(work);
        var worker = new Thread(result, phase);
        worker.setDaemon(true);
        worker.start();
        worker.join(LIMIT_MS);
        if (worker.isAlive()) {
            System.out.printf("TIMEOUT %s %d ms%n", phase, LIMIT_MS);
            Arrays.stream(worker.getStackTrace()).limit(24).forEach(frame -> System.out.println("  at " + frame));
            System.exit(124);
        }
        return result.get();
    }

    static String stats(double[] samples) {
        Arrays.sort(samples);
        return String.format(Locale.ROOT, "median=%.2f ms min=%.2f ms", samples[samples.length / 2], samples[0]);
    }

    public static void main(String[] args) throws Exception {
        Family family = FAMILIES.stream().filter(f -> f.name.equals(args[0])).findFirst().orElseThrow();
        int n = Integer.parseInt(args[1]);
        boolean verbose = args[2].equals("verbose");
        int samples = args.length > 3 ? Integer.parseInt(args[3]) : 3;
        if (args.length > 4) LIMIT_MS = Integer.parseInt(args[4]);
        System.out.printf("%s N=%d %s%n", family.name, n, args[2]);
        String warmup = family.source.apply(family.warmupSize);
        for (int i = 0; i < 12; i++) compile(warmup, false);

        String source = family.source.apply(n);
        double[] analysis = new double[samples], format = new double[samples];
        for (int i = 0; i < analysis.length; i++) {
            int sample = i;
            var diagnostics = limited(verbose ? "verbose-analyze" : "quiet-analyze", () -> {
                long start = System.nanoTime();
                var notes = compile(source, verbose);
                analysis[sample] = (System.nanoTime() - start) / 1e6;
                return notes;
            });
            System.out.printf(Locale.ROOT, "  analyze %.2f ms %s diagnostics=%d%n",
                    analysis[i], outcome(diagnostics), diagnostics.size());
            if (!outcome(diagnostics).equals("OK")) System.exit(1);
            if (verbose) {
                limited("format", () -> {
                    long start = System.nanoTime();
                    int chars = 0, leaves = 0;
                    for (var d : diagnostics) {
                        String message = d.getMessage(Locale.ROOT);
                        chars += message.length();
                        if (d.getCode().startsWith("compiler.note.verbose.resolve")
                                && d.getPosition() == source.indexOf("leaf(0)")) leaves++;
                    }
                    format[sample] = (System.nanoTime() - start) / 1e6;
                    System.out.printf(Locale.ROOT, "  format %.2f ms chars=%d leaf notes=%d%n",
                            format[sample], chars, leaves);
                    return null;
                });
            }
        }
        System.out.println("  analyze " + stats(analysis));
        if (verbose) System.out.println("  format " + stats(format));
    }
}
