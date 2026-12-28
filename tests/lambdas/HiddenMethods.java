import java.util.function.*;
class HiddenMethods {
    Integer va(int... a) { return null; }
    static Integer sva(Object o, int... a) { return null; }
    static Object[] arr(Object... a) { return a; }
    interface A { int a(HiddenMethods x, Integer i, Integer j); }
    interface B { int b(Object o, Integer i); }
    interface C { Object c(String s); }
    interface G<T> { int g(T t, Integer u); }
    static class Sub extends HiddenMethods { <T> T gen(T t, Integer... x) { return null; } Integer va(int... a) { return null; } }
    interface Few { int f(Sub s, Integer i, Integer j, Integer k); }
    int few(int i, long j, Object... o) { return 3; }
    static <T> T sgen(T... t) { return t[0]; }
    static class Outer<T> { T same(T t) { return t; } class In2 { } }
    static class OS extends Outer<Integer> { IntUnaryOperator u = super::same; ToIntFunction<Integer> w = super::same; }
    class In { In(Integer x) { } In(int x, String s) { } Integer v() { return null; } }
    interface MkI { In mk(Integer i, String s); }
    static class P { Integer pv(int i) { return null; } }
    static class Q extends P {
        interface W { int w(Integer i); }
        W w = super::pv;
        IntSupplier s() { return super::hashCode; }
    }
    static void run(String n, Runnable f) {
        try { f.run(); System.out.println(n + " ok"); } catch (RuntimeException e) {
            StringBuilder b = new StringBuilder(n).append(' ').append(e instanceof ClassCastException ? "cast" : e.getMessage());
            for (StackTraceElement x : e.getStackTrace()) if (!x.getClassName().startsWith("java.")) b.append(' ').append(x.getMethodName()).append(':').append(x.getLineNumber());
            System.out.println(b);
        }
    }
    @SuppressWarnings("unchecked")
    public static void main(String[] args) {
        A a = HiddenMethods::va;
        run("a0", () -> a.a(null, 1, 2));
        run("a1", () -> a.a(new HiddenMethods(), null, 2));
        run("a2", () -> a.a(new HiddenMethods(), 1, null));
        run("a3", () -> a.a(new HiddenMethods(), 1, 2));
        B b = HiddenMethods::sva;
        run("b1", () -> b.b(1, null));
        run("b2", () -> b.b(1, 2));
        HiddenMethods o = new HiddenMethods();
        B b2 = HiddenMethods::sva;
        ToIntFunction<Integer> f = o::va;
        run("f1", () -> f.applyAsInt(null));
        run("f2", () -> f.applyAsInt(3));
        G<HiddenMethods> g = HiddenMethods::va;
        run("g0", () -> g.g(null, 3));
        run("g1", () -> ((G) g).g("s", 3));
        run("g2", () -> g.g(o, 3));
        MkI mk = o.new In(1).v() == null ? null : null;
        run("w1", () -> new Q().w.w(null));
        run("w2", () -> new Q().w.w(5));
        Function<Integer, int[]> n = int[]::new;
        run("n1", () -> n.apply(null));
        run("n2", () -> n.apply(-1));
        Function<Integer, Integer[][]> n3 = Integer[][]::new;
        run("n3", () -> n3.apply(-1));
        run("n4", () -> n3.apply(null));
        Function<int[], int[]> c = int[]::clone;
        run("c", () -> c.apply(null));
        class Loc { Loc(int i) { } }
        Function<Integer, Loc> l = Loc::new;
        run("l", () -> l.apply(null));
        Few few = Sub::few, few2 = Sub::gen;
        run("few1", () -> few.f(null, 1, 2, 3)); run("few2", () -> few.f(new Sub(), null, 2, 3)); run("few3", () -> few.f(new Sub(), 1, null, 3)); run("few4", () -> few.f(new Sub(), 1, 2, null));
        run("few5", () -> few2.f(new Sub(), 1, null, 3));
        ToIntFunction<Sub> sv = Sub::va; run("sv", () -> sv.applyAsInt(new Sub()));
        ToIntFunction<Integer> ss = Sub::sva, sg = Sub::sgen, bv = new Sub()::va; run("ss", () -> ss.applyAsInt(1)); run("sg", () -> sg.applyAsInt(null)); run("bv", () -> bv.applyAsInt(1));
        ToIntBiFunction<Integer, Integer> gg = new Sub()::gen; run("gg", () -> gg.applyAsInt(1, 2));
        run("os", () -> new OS().w.applyAsInt(null)); run("os2", () -> new OS().u.applyAsInt(1));
        class D { String s = ((IntFunction<Integer>) o::va).apply(4) + ""; int t = ((ToIntFunction<Integer>) o::va).applyAsInt(4); }
        run("d", () -> new D());
        run("e", () -> { class E { int t = ((ToIntFunction<Integer>) o::va).applyAsInt(4); } new E(); });
    }
}
