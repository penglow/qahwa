import java.util.function.*;
class FieldReferences {
    static IntUnaryOperator[] R2 = { FieldReferences::t, id(x -> t(x)), FieldReferences::t, x -> { IntUnaryOperator i = FieldReferences::t; return i.applyAsInt(x); }, FieldReferences::t };
    static IntUnaryOperator R3 = true ? FieldReferences::t : null;
    static Object o1 = new IntUnaryOperator[] { FieldReferences::t, FieldReferences::t }, o2 = new IntUnaryOperator[] { FieldReferences::t, FieldReferences::t };
    static int early = 0;
    static { for (IntUnaryOperator f : (IntUnaryOperator[]) o1) run("o1", f); for (IntUnaryOperator f : (IntUnaryOperator[]) o2) run("o2", f); for (IntUnaryOperator f : R2) run("R2", f); run("R3", R3); }
    static int t(int... a) { throw new RuntimeException("t"); }
    static IntUnaryOperator A = FieldReferences::t;
    static final IntUnaryOperator B = FieldReferences::t;
    static IntUnaryOperator C = x -> { IntUnaryOperator i = FieldReferences::t; return i.applyAsInt(x); };
    static Supplier<IntUnaryOperator> D = () -> FieldReferences::t;
    static IntUnaryOperator E = id(FieldReferences::t);
    static IntUnaryOperator F = new Object() { IntUnaryOperator f = FieldReferences::t; IntUnaryOperator m() { return f; } }.m();
    static IntUnaryOperator G;
    static { G = FieldReferences::t; }
    static IntUnaryOperator H = new Object() { IntUnaryOperator m() { return FieldReferences::t; } }.m();
    static final IntUnaryOperator I = id(x -> { throw new RuntimeException("l"); });
    IntUnaryOperator a = FieldReferences::t;
    final IntUnaryOperator b = FieldReferences::t;
    IntUnaryOperator c = x -> { IntUnaryOperator i = FieldReferences::t; return i.applyAsInt(x); };
    IntUnaryOperator d;
    { d = FieldReferences::t; }
    IntUnaryOperator e = x -> t();
    static IntUnaryOperator[] R = { FieldReferences::t, x -> t(x) };
    IntUnaryOperator[] r = { FieldReferences::t, x -> t(x) };
    IntUnaryOperator k;
    FieldReferences() { k = FieldReferences::t; }
    static IntUnaryOperator id(IntUnaryOperator f) { return f; }
    static void run(String n, IntUnaryOperator f) {
        try { f.applyAsInt(1); } catch (RuntimeException e) {
            StringBuilder b = new StringBuilder(n);
            for (StackTraceElement x : e.getStackTrace()) b.append(' ').append(x.getMethodName());
            System.out.println(b);
        }
    }
    interface Z { IntUnaryOperator Q = FieldReferences::t; IntUnaryOperator P = x -> t(x); }
    public static void main(String[] args) {
        run("A", A); run("B", B); run("C", C); run("D", D.get()); run("E", E); run("F", F); run("G", G); run("H", H); run("I", I);
        FieldReferences n = new FieldReferences();
        run("a", n.a); run("b", n.b); run("c", n.c); run("d", n.d); run("e", n.e); run("R", R[0]); run("R1", R[1]); run("r", n.r[0]); run("r1", n.r[1]); run("k", n.k);
        run("Q", Z.Q); run("P", Z.P);
        IntUnaryOperator loc = FieldReferences::t;
        run("loc", loc);
        IntUnaryOperator w = x -> { IntUnaryOperator i = FieldReferences::t; return i.applyAsInt(x); };
        run("w", w);
    }
}
