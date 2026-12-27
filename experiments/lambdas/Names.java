import java.util.function.*;
import java.util.*;
public class Names {
    static Runnable S = () -> trace("static field");
    Runnable f = () -> trace("field");
    static { Runnable r = () -> trace("static init"); r.run(); }
    { Runnable r = () -> trace("init block"); r.run(); }
    Names() { Runnable r = () -> trace("ctor"); r.run(); }
    static void trace(String s) {
        System.out.println(s);
        for (var e : new Throwable().getStackTrace()) System.out.println("   " + e);
    }
    static void bare() { trace("ref"); }
    void inst() { trace("inst ref"); }
    void varargs(Object... o) { trace("varargs"); }
    <T extends Comparable<T> & Runnable> void mix(T t) { Runnable r = t::run; r.run(); }
    static class Nested { void m() { Runnable r = () -> { Runnable q = () -> trace("nested in nested"); q.run(); }; r.run(); } }
    interface I { default void d() { Runnable r = () -> trace("interface"); r.run(); } }
    public static void main(String[] args) {
        S.run();
        Names m = new Names();
        m.f.run();
        Runnable a = () -> { Runnable b = () -> trace("inner"); Runnable c = () -> trace("inner2"); b.run(); c.run(); };
        Runnable d = () -> trace("after");
        a.run(); d.run();
        ((Runnable) Names::bare).run();
        ((Runnable) m::inst).run();
        ((Runnable) m::varargs).run();
        ((Consumer<Object[]>) m::varargs).accept(null);
        new Nested().m();
        new I() {}.d();
        class Local { void m() { Runnable r = () -> trace("local"); r.run(); } }
        new Local().m();
        new Object() { void m() { Runnable r = () -> trace("anon"); r.run(); } }.m();
        Supplier<Names> s = Names::new; s.get();
        Runnable e = () -> new Object() { void m() { Runnable r = () -> trace("anon in lambda"); r.run(); } }.m(); e.run();
        Function<Integer,int[]> g = int[]::new; 
        try { g.apply(-1); } catch (Exception x) { x.printStackTrace(System.out); }
        Function<Object,String> h = String.class::cast;
        try { h.apply(1); } catch (Exception x) { System.out.println(x); }
        try { Function<String,Integer> k = String::length; k.apply(null); } catch (Exception x) { x.printStackTrace(System.out); }
        try { String z = null; Supplier<Integer> k = z::length; } catch (Exception x) { x.printStackTrace(System.out); }
        try { @SuppressWarnings({"unchecked","rawtypes"}) Function<Object,Integer> k = (Function) (Function<String,Integer>) String::length; k.apply(1); } catch (Exception x) { x.printStackTrace(System.out); }
        try { @SuppressWarnings({"unchecked","rawtypes"}) Function<Object,Integer> k = (Function) (Function<String,Integer>) q -> 1; k.apply(1); } catch (Exception x) { x.printStackTrace(System.out); }
    }
}
