import java.util.function.*;
class OneLineBodies {
    static IntBinaryOperator A = (x, y) -> (x
        % y);
    static IntBinaryOperator B = (x, y) -> x
        % y;
    static IntBinaryOperator C = (x, y) -> { return (x
        % y); };
    static int d(int x, int y) { return (x
        / y); }
    static int e(int x, int y) { return x
        / y; }
    static IntBinaryOperator F = (x, y) -> (1 + x
        / y);
    static IntBinaryOperator G = (x, y) -> Integer.valueOf(x
        / y);
    static IntBinaryOperator H = (x, y) -> (
       (x)
        / y);
    static Supplier<Object> I = () -> (new int[2]
       [
        3]);
    static Supplier<Object> J = () -> (((String) null)
        .length());
    static Supplier<Object> K = () -> (((String)
        null).length() + 1
        );
    static void run(String n, IntBinaryOperator f) {
        try { f.applyAsInt(1, 0); } catch (RuntimeException e) { show(n, e); }
    }
    static void show(String n, Throwable e) {
            StringBuilder b = new StringBuilder(n).append(' ').append(e.getMessage());
            for (StackTraceElement x : e.getStackTrace()) if (!x.getClassName().startsWith("java.")) b.append(' ').append(x.getMethodName()).append(':').append(x.getLineNumber());
            System.out.println(b);
    }
    static void run(String n, Supplier<Object> f) {
        try { f.get(); } catch (RuntimeException e) { show(n, e); }
    }
    public static void main(String[] args) {
        run("A", A); run("B", B); run("C", C); run("d", OneLineBodies::d); run("e", OneLineBodies::e); run("F", F); run("G", G); run("H", H); run("I", I); run("J", J); run("K", K);
    }
}
