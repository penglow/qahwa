import java.util.function.*;
class LambdaLines {
    static Integer z(int i) { return null; }
    static String s() { return null; }
    static void run(String n, Runnable f) {
        try { f.run(); System.out.println(n + " ok"); } catch (RuntimeException e) {
            StringBuilder b = new StringBuilder(n).append(' ').append(e.getMessage());
            for (StackTraceElement x : e.getStackTrace()) if (!x.getClassName().startsWith("java.")) b.append(' ').append(x.getMethodName()).append(':').append(x.getLineNumber());
            System.out.println(b);
        }
    }
    static int one() { return 1; }
    public static void main(String[] args) {
        run("a", () -> { boolean b = one() == ((UnaryOperator<Integer>)
            (x) -> null).apply(2); });
        run("b", () -> { boolean b = one() ==
            z(
            2); });
        run("c", () -> { if (one() == ((UnaryOperator<Integer>)
            (x) -> null).apply(2)) { } });
        run("d", () -> { if (((UnaryOperator<Integer>)
            (x) -> null).apply(2) == one()) { } });
        run("e", () -> { int i = one() + ((UnaryOperator<Integer>)
            (x) -> null).apply(2); });
        run("f", () -> { int i = ((UnaryOperator<Integer>)
            (x) -> null)
            .apply(2); });
        run("g", () -> { if (one() == ((UnaryOperator<Integer>)
            LambdaLines::z).apply(2)) { } });
        run("h", () -> { if (one() == (
            z(2))) { } });
        run("j", () -> { Predicate<String> o = (
            s())::equals; });
        run("k", () -> { Predicate<String> o = ((
            s()
            ))::equals; });
        run("l", () -> { Predicate<String> o = (
            (String)
            s()
            )::equals; });
        run("m", () -> { Predicate<String> o = LambdaLines
            .s()
            ::equals; });
    }
}
