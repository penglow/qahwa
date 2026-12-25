/** Values of a wrong class in generic types: where they are noticed, or that nothing does. Then the case ends with a
 * NumberFormatException that shows what has run. The argument is the number of the case. */
class Pollution {
    static class Box<T> {
        T v;
        T[] all;
        T get() { return v; }
        void set(T t) { print("[set] "); v = t; }
    }
    static class Words extends Box<String> { void set(String s) { print("[Words.set] "); } }
    interface Z { void run(); }
    static class A { void m() { } }
    static class B extends A { }
    static <T> Box<T> bad(Object o) { Box b = new Box(); b.v = o; return b; }
    static <T> T id(T t) { print("[id] "); return t; }
    static <T> T unchecked(Object o) { return (T) o; }
    static void takesObject(Object o) { print("[takesObject] "); }
    static int noisy(String s) { print("[" + s + "] "); return 0; }
    static void two(String s, int i) { }
    static <T> T[] list(T... ts) { return ts; }
    static <T> T[] both(T a, T b) { return list(a, b); }
    static int zero;
    static String log;

    static void print(Object o) { log += o; }

    static void run(int k) {
        Box<String> s = bad(1);
        Box<B> b = bad(new A());
        Box<Integer> i = bad("str");
        switch (k) {
            case 0 -> { Object o = s.get(); }
            case 1 -> { String o = s.get(); }
            case 2 -> { A a = b.get(); }
            case 3 -> b.get().m();
            case 4 -> { var v = s.get(); }
            case 5 -> s.get();
            case 6 -> s.get().hashCode();
            case 7 -> s.get().getClass();
            case 8 -> takesObject(s.get());
            case 9 -> id(s.get());
            case 10 -> two(s.get(), noisy("second"));
            case 11 -> { String o = "a" + s.get(); }
            case 12 -> { String o = "a" + i.get(); print(o + " "); }
            case 13 -> { s.v += "x"; print(((Object) ((Box) s).v) + " "); }
            case 14 -> print((s.get() == null) + " ");
            case 15 -> print((s.get() == "x") + " ");
            case 16 -> print((s.get() instanceof String) + " ");
            case 17 -> { Object o = zero == 0 ? s.get() : null; }
            case 18 -> { int n = i.get(); }
            case 19 -> print(i.get() + " ");
            case 20 -> ((Box) new Words()).set(1);
            case 21 -> ((Box) new Box<String>()).set(1);
            case 22 -> { String[] a = both("a", "b"); }
            case 23 -> { Object a = both("a", "b"); print(a.getClass().getName() + " "); }
            case 24 -> print(both("a", "b").length + " ");
            case 25 -> { Object a = list("a", "b"); print(a.getClass().getName() + " "); }
            case 26 -> { Object a = list(1, "b"); print(a.getClass().getName() + " "); }
            case 27 -> { Box<String> z = new Box<>(); ((Box) z).all = new Object[1]; int n = z.all.length; }
            case 28 -> { String[] o = new String[1]; o[0] = s.get(); }
            case 29 -> { Comparable<String> c = unchecked(new A()); c.compareTo("s"); }
            case 30 -> Pollution.<Comparable<String>>unchecked(new A()).hashCode();
            case 31 -> { Object o = s.v; }
            case 32 -> s.v.length();
            case 33 -> i.v++;
            case 34 -> { Object[] o = new String[1]; o[noisy("index") + 5] = noisy("value"); }
            case 35 -> { Box<Z> z = bad("x"); z.get().run(); }
            case 36 -> { long n = i.get(); }
            case 37 -> { Object o = id(id(s).get()); }
        }
    }
    public static void main(String[] args) {
        log = "";
        run(Integer.parseInt(args[0]));
        Integer.parseInt(log + "nothing noticed");
    }
}
