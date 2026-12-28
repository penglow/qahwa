class BridgesOfTwo {
    interface Two<A, B> { B go(A a, A b); }
    interface IntRes { Integer go(Integer a, Integer b); }
    interface X extends
       IntRes, Two<Integer, Integer> { }
    interface X2 extends
       Two<Integer, Integer>, IntRes { }
    interface X3 extends X { }
    interface X4 extends X2 { Integer go(Integer a, Integer b); }
    interface X5 extends
       X4, Two<Integer, Integer> { }
    static class Impl implements X { public Integer go(Integer a, Integer b) { t(); return 0; } }
    static void t() { StackTraceElement[] s = new Throwable().getStackTrace(); for (int i = 1; i < s.length; i++) System.out.print(s[i] + " "); System.out.println(); }
    static <T> Object two(Two<T, ?> x, T t) { return x.go(t, t); }
    static void res(IntRes x) { x.go(1, 1); }
    public static void main(String[] args) {
        X a = (x, y) -> { t(); return x; };
        two(a, 3); res(a);
        X2 b = (x, y) -> { t(); return x; };
        two(b, 3); res(b);
        X3 c = (x, y) -> { t(); return x; };
        two(c, 3); res(c);
        X4 d = (x, y) -> { t(); return x; };
        d.go(1, 2); two(d, 3); res(d);
        X5 e = (x, y) -> { t(); return x; };
        e.go(1, 2); res(e);
        Impl i = new Impl();
        i.go(1, 2); two(i, 3); res(i);
    }
}
