import java.util.*;

// JLS 14.3, 8.9, 8.10: a class in a method, and an anonymous one, can have records, enums and interfaces inside.
class MembersOfLocalClasses {
    interface Op { int run(int a); }
    public static void main(String[] args) {
        class C {
            record R(int x) { R { if (x < 0) x = -x; } int twice() { return 2 * x; } record In(R r) { } }
            enum E { A { int k() { return 1; } }, B { int k() { return 2; } }; abstract int k(); static final int N = 5; }
            interface S { }
            record P(int a) implements S { }
            record Q(E e, S s) implements S { }
            int f(S s) {
                return switch (s) {
                    case P(var a) -> a;
                    case Q(E e, P(int a)) when a > 3 -> e.k() + a;
                    case Q(var e, var t) -> e.ordinal() + f(t);
                    default -> -1;
                };
            }
            int g() { return new R(-4).twice() + E.B.k() + E.values().length + E.N; }
        }
        C c = new C();
        System.out.println(c.g() + " " + c.f(new C.Q(C.E.B, new C.P(7))) + " " + c.f(new C.Q(C.E.B, new C.Q(C.E.A, new C.P(1)))));
        System.out.println(new C.R.In(new C.R(3)) + " " + C.E.valueOf("A") + " " + new C.P(1).equals(new C.P(1)));
        Op op = new Op() {
            record Pair(int a, int b) { int sum() { return a + b; } }
            enum Mode { PLUS, MINUS }
            public int run(int a) {
                int n = 0;
                for (Mode m : Mode.values()) n += switch (m) { case PLUS -> new Pair(a, 1).sum(); case MINUS -> -m.ordinal(); };
                return n;
            }
        };
        System.out.println(op.run(10));
        Runnable r = () -> {
            class D { enum F { X } record T(F f) { } }
            if ((Object) new D.T(D.F.X) instanceof D.T(var f)) System.out.println(f + " " + new D.T(f));
        };
        r.run();
    }
}
