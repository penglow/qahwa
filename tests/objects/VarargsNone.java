import java.util.*;
import java.util.function.*;

// Methods of objects that take any number of arguments, called with none.
public class VarargsNone {
    interface I<T> { int of(T... t); default String all(T... t) { return "all" + t.length; } }
    static abstract class A { abstract int n(Object... o); int twice(int... a) { return a.length * 2; } }
    static class B extends A implements I<String> {
        B me;
        int n(Object... o) { return o.length; }
        public int of(String... s) { return s.length + 10; }
        int own() { return n() + this.n() + twice() + super.twice() + of(); }
        class In { int up() { return n() + B.this.of(); } }
    }
    static B b() { System.out.print("b "); return new B(); }
    int count(int... a) { return a.length; }
    void hi(String... s) { System.out.println("hi " + s.length); }
    public static void main(String[] args) {
        VarargsNone v = new VarargsNone();
        System.out.println(v.count() + new VarargsNone().count() + v.count(1, 2) + v.count(new int[3]));
        v.hi();
        A a = new B(); I<String> i = new B();
        System.out.println(a.n() + " " + a.twice() + " " + i.of() + " " + i.all() + " " + b().own() + " " + b().n() + " " + b().new In().up());
        Supplier<Integer> s = v::count; System.out.println(s.get());
        IntSupplier t = () -> v.count(); System.out.println(t.getAsInt());
        try { b().me.n(); } catch (NullPointerException e) { System.out.println(e.getMessage()); }
    }
}
