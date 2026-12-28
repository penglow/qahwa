import java.util.function.*;
class LocalAndBridges {
    interface Two<A, B> { B go(A a, A b); }
    interface IntTwo extends
        Two<Integer, Integer> {
        Integer go(Integer a, Integer b); }
    interface Plain extends Two<Integer, Integer> { }
    interface Third extends IntTwo { }
    interface Fourth extends IntTwo { Integer go(Integer a, Integer b); }
    interface Res<A> { Object go(A a, A b); }
    interface Both extends Res<Integer>, Two<Integer, Integer> { Integer go(Integer a, Integer b); }
    interface Both2 extends Two<Integer, Integer>, Res<Integer> { }
    static class Impl implements IntTwo { public Integer go(Integer a, Integer b) { t(); return 0; } }
    static void t() { StackTraceElement[] s = new Throwable().getStackTrace(); for (int i = 1; i < s.length; i++) System.out.print(s[i] + " "); System.out.println(); }
    static <T> Object two(Two<T, ?> x, T t) { return x.go(t, t); }
    static <T> Object res(Res<T> x, T t) { return x.go(t, t); }
    int z;
    class Inn { Inn() { t(); } }
    static class Nest { Nest() { t(); } }
    static Supplier<Object> stat() {
        class L { L() { t(); } }
        return L::new;
    }
    static Supplier<Object> cap(int k) {
        class L { L() { t(); if (k > 5) t(); } }
        return L::new;
    }
    Supplier<Object> inst() {
        class L { L() { t(); } }
        return L::new;
    }
    Supplier<Object> inst2() {
        class L { L() { z++; t(); } }
        return L::new;
    }
    static Supplier<Object> loc3() {
        class L { L() { t(); } class M { M() { t(); } Supplier<Object> s() { return M::new; } } }
        return new L().new M().s();
    }
    static Supplier<Object> loc4() {
        interface I { class N { N() { t(); } } }
        return I.N::new;
    }
    public static void main(String[] args) {
        IntTwo i = (x, y) -> { t(); return x; };
        i.go(1, 2); two(i, 3);
        Plain p = (x, y) -> { t(); return x; };
        p.go(1, 2); two(p, 3);
        Third h = (x, y) -> { t(); return x; };
        h.go(1, 2); two(h, 3);
        Fourth f = (x, y) -> { t(); return x; };
        f.go(1, 2); two(f, 3);
        Both b = (x, y) -> { t(); return x; };
        b.go(1, 2); two(b, 3); res(b, 4);
        Both2 b2 = (x, y) -> { t(); return x; };
        b2.go(1, 2); two(b2, 3); res(b2, 4);
        Impl m = new Impl(); m.go(1, 2); two(m, 3);
        stat().get(); cap(1).get(); new LocalAndBridges().inst().get(); new LocalAndBridges().inst2().get(); loc3().get(); loc4().get();
        Supplier<Object> n = Nest::new, in = new LocalAndBridges().mk(); n.get(); in.get();
    }
    Supplier<Object> mk() { return Inn::new; }
}
