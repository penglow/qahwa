import java.io.Serializable;
import java.util.*;
import java.util.function.*;

/** Heap pollution at run time: where the ClassCastException (or none) appears. Prints one line per case. */
@SuppressWarnings({"unchecked", "rawtypes", "unused"})
class Pollution {
    static class Box<T> { T v; T get() { return v; } void set(T t) { System.out.print("[set ran] "); v = t; } T[] arr; }
    static class SBox extends Box<String> { void set(String s) { System.out.print("[SBox.set ran] "); } }
    static class A { void m() {} int f; }
    static class B extends A {}
    static <T> T id(T t) { System.out.print("[id ran] "); return t; }
    static <T> T unchecked(Object o) { return (T) o; }
    static void takesObject(Object o) { System.out.print("[takesObject ran] "); }
    static int noisy(String s) { System.out.print("[" + s + "] "); return 0; }
    static void two(String s, int i) {}
    static <T> T[] mk(T... ts) { return ts; }
    static <T> T[] mk2(T a, T b) { return mk(a, b); }
    interface Act { void run() throws Throwable; }
    static int n;

    static void t(String name, Act a) {
        System.out.print(name + ": ");
        try { a.run(); System.out.println("no exception"); }
        catch (Throwable e) {
            StackTraceElement s = e.getStackTrace()[0];
            System.out.println(e + "\n      at " + s.getClassName() + "." + s.getMethodName());
        }
    }
    static <T> Box<T> bad(Object o) { Box b = new Box(); b.v = o; return b; }

    public static void main(String[] x) {
        Box<String> s = bad(1);
        Box<B> b = bad(new A());
        Box<Integer> i = bad("str");
        t("Object o = get()", () -> { Object o = s.get(); });
        t("String o = get()", () -> { String o = s.get(); });
        t("A a = Box<B>(holding A).get()", () -> { A a = b.get(); });
        t("Box<B>(holding A).get().m()", () -> { b.get().m(); });
        t("var v = get()", () -> { var o = s.get(); });
        t("get() discarded", () -> { s.get(); });
        t("get().hashCode()", () -> { s.get().hashCode(); });
        t("get().getClass()", () -> { s.get().getClass(); });
        t("takesObject(get())", () -> takesObject(s.get()));
        t("id(get()) discarded", () -> id(s.get()));
        t("two(get(), noisy())", () -> two(s.get(), noisy("second argument evaluated")));
        t("\"a\" + get() [String]", () -> { String o = "a" + s.get(); });
        t("\"a\" + get() [Integer]", () -> { String o = "a" + i.get(); });
        t("v += \"x\" [String]", () -> { Box<String> z = bad(1); z.v += "x"; System.out.print(((Object) ((Box) z).v) + " "); });
        t("get() == null", () -> { boolean q = s.get() == null; });
        t("get() == \"x\"", () -> { boolean q = s.get() == "x"; });
        t("get() instanceof String", () -> { boolean q = s.get() instanceof String; System.out.print(q + " "); });
        t("Object o = c ? get() : null", () -> { Object o = n == 0 ? s.get() : null; });
        t("Object o = switch -> get()", () -> { Object o = switch (n) { default -> s.get(); }; });
        t("int k = Box<Integer>(holding String).get()", () -> { int k = i.get(); });
        t("println(Box<Integer>.get())", () -> System.out.print(i.get() + " "));
        t("for (String e : List holding 1)", () -> { List l = new ArrayList(List.of(1)); for (String e : (List<String>) l) {} });
        t("for (Object e : List<String> holding 1)", () -> { List l = new ArrayList(List.of(1)); for (Object e : (List<String>) l) {} });

        t("bridge: ((Box) new SBox()).set(1)", () -> ((Box) new SBox()).set(1));
        t("raw set into plain Box<String>", () -> ((Box) new Box<String>()).set(1));

        t("lambda, unused String parameter given 1", () -> { Function<String, String> f = q -> "k"; ((Function) f).apply(1); });
        t("lambda, generic target T given anything", () -> { Function<Object, String> f = q -> "k"; ((Function) f).apply(1); });
        t("lambda returning polluted value to Object", () -> { Supplier<String> f = () -> unchecked(1); Object o = f.get(); });
        t("lambda returning s.get() to Object", () -> { Supplier<String> f = () -> s.get(); Object o = f.get(); });
        t("method ref s::get, result to Object", () -> { Supplier<String> f = s::get; Object o = f.get(); });
        t("method ref s::get, result discarded", () -> { Supplier<String> f = s::get; f.get(); });
        t("method ref Box::get, result to Object", () -> { Function<Box<String>, String> f = Box::get; Object o = f.apply(s); });
        t("method ref i::get as IntSupplier", () -> { IntSupplier f = i::get; f.getAsInt(); });
        t("method ref String::length given 1", () -> { Function<String, Integer> f = String::length; ((Function) f).apply(1); });
        t("method ref to static taking Object, String target, given 1", () -> { Consumer<String> f = Pollution::takesObject; ((Consumer) f).accept(1); });
        t("anonymous class, unused String parameter given 1", () -> { Function<String, String> f = new Function<>() { public String apply(String q) { return "k"; } }; ((Function) f).apply(1); });

        t("String[] a = mk2(\"a\",\"b\")", () -> { String[] a = mk2("a", "b"); });
        t("Object a = mk2(\"a\",\"b\")", () -> { Object a = mk2("a", "b"); System.out.print(a.getClass().getSimpleName() + " "); });
        t("mk2(\"a\",\"b\").length", () -> { int a = mk2("a", "b").length; });
        t("mk(\"a\",\"b\") class", () -> { Object a = mk("a", "b"); System.out.print(a.getClass().getSimpleName() + " "); });
        t("mk(1,\"b\") class", () -> { Object a = mk(1, "b"); System.out.print(a.getClass().getSimpleName() + " "); });
        t("T[] field holding Object[], length", () -> { Box<String> z = new Box<>(); ((Box) z).arr = new Object[1]; int k = z.arr.length; });
        t("Object[] o = new String[1]; o[0] = 1", () -> { Object[] o = new String[1]; o[0] = 1; });
        t("Object[] o = new String[1]; o[5] = 1", () -> { Object[] o = new String[1]; o[5] = 1; });
        t("Object[] o = null; o[0] = noisy", () -> { Object[] o = null; o[noisy("index")] = noisy("value"); });
        t("Object[][] o = new String[1][]; o[0] = new Object[0]", () -> { Object[][] o = new String[1][]; o[0] = new Object[0]; });
        t("String[] = Box<String>(holding 1) element", () -> { String[] o = new String[1]; o[0] = s.get(); });
        t("Runnable[] store of String", () -> { Object[] o = new Runnable[1]; o[0] = "s"; });

        t("(Runnable & Serializable) \"str\"", () -> { var r = (Runnable & Serializable) (Object) "str"; });
        t("(Runnable & Serializable) 'new A'", () -> { var r = (Runnable & Serializable) (Object) new A(); });
        t("(Runnable & Comparable & Serializable) new A", () -> { var r = (Runnable & Comparable<String> & Serializable) (Object) new A(); });
        t("(String) new A", () -> { Object o = new A(); String r = (String) o; });
        t("(A) \"s\"", () -> { Object o = "s"; A r = (A) o; });
        t("(int[]) new String[0]", () -> { Object o = new String[0]; int[] r = (int[]) o; });
        t("(String[][]) new A[0]", () -> { Object o = new A[0]; String[][] r = (String[][]) o; });
        t("(Runnable) lambda", () -> { Supplier<String> q = () -> ""; Object o = q; Runnable r = (Runnable) o; });
        t("(int)(Object) \"s\"", () -> { Object o = "s"; int r = (int) o; });
        t("(long)(Object) 1", () -> { Object o = 1; long r = (long) o; });
        t("Runnable r = unchecked(\"s\"); r.run()", () -> { Runnable r = unchecked("s"); r.run(); });
        t("Pollution.<Runnable>unchecked(\"s\").hashCode()", () -> Pollution.<Runnable>unchecked("s").hashCode());
        t("record pattern P<String>(Object q) holding 1", () -> { P<String> p = (P<String>) (P) new P<Object>(1); if (p instanceof P<String>(Object q)) System.out.print("matched "); });
        t("record pattern P<String>(var _) holding 1", () -> { P<String> p = (P<String>) (P) new P<Object>(1); if (p instanceof P<String>(var _)) System.out.print("matched "); });
        t("TreeMap put of non-comparable", () -> new TreeMap<Object, Object>().put(new A(), 1));
        t("throw polluted", () -> { Box<RuntimeException> r = bad("x"); throw r.get(); });
        t("sneaky throw of checked", () -> Pollution.<RuntimeException>sneaky(new Exception("checked")));
    }
    static <E extends Throwable> void sneaky(Throwable e) throws E { throw (E) e; }
    record P<T>(T t) {}
}
