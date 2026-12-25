/** Wrong objects inside generic types: where the cast that fails stands, for `tools/compare/failures`. */
@SuppressWarnings({"unchecked", "rawtypes", "unused"})
class Casts {
    static class Box<T> {
        T v;
        T[] arr;
        Box(T t) { v = t; }
        T get() { return v; }
        void set(T t) { say("set"); v = t; }
        T first() { return arr[0]; }
        T swap(T t) { T old = v; v = t; return old; }
    }
    static class SBox extends Box<String> {
        SBox() { super("s"); }
        void set(String s) { say("SBox.set"); }
        String get() { return "own"; }
    }
    static class LateBox<T extends CharSequence> extends Box<T> {
        LateBox(T t) { super(t); }
        void set(T t) { say("LateBox.set"); }
    }
    static class Num<N extends Number> {
        N n;
        N get() { return n; }
        int whole() { return n.intValue(); }
        double sum(N a) { return a.doubleValue() + n.doubleValue(); }
    }
    static class A implements Named, Aged {
        int f = 7;
        public String name() { return "A"; }
        public int age() { return 3; }
        A self() { return this; }
    }
    static class B extends A { int g = 8; }
    static class OnlyNamed implements Named { public String name() { return "only"; } }
    interface Named { String name(); }
    interface Aged { int age(); }
    static class Both<T extends Named & Aged> {
        T t;
        String name() { return t.name(); }
        int age() { return t.age(); }
        Aged aged() { return t; }
        Named named() { return t; }
        int given() { return ageOf(t); }
    }
    static int ageOf(Aged a) { return a.age(); }
    interface Sink<T> { void take(T t, int n); }
    static class Words implements Sink<String> { public void take(String s, int n) { say("Words " + n); } }
    static abstract class Middle<T> { public void take(T t, int n) { say("Middle " + n); } }
    static class Joined extends Middle<Integer> implements Sink<Integer> { }
    static class Pair<X, Y extends Comparable<Y>> {
        X x; Y y;
        Pair(X x, Y y) { this.x = x; this.y = y; }
        int compare(Pair<X, Y> o) { return y.compareTo(o.y); }
    }
    static class Own implements Comparable<Own> { public int compareTo(Own o) { return 0; } }

    static void say(String s) { System.out.println(s); }
    static int noisy(String s) { say(s); return 0; }
    static void takesObject(Object o) { say("takesObject"); }
    static void takesText(String s, int n) { say("takesText"); }
    static void many(String... s) { say("many"); }
    static void manyObjects(Object... s) { say("manyObjects"); }
    static boolean yes() { return true; }

    static Box<String> strings() { return new Box(1); }
    static Box<B> bs() { return new Box(new A()); }
    static Box<Integer> ints() { return new Box("str"); }
    static Box<Integer> good() { return new Box(41); }
    static Box<String> arrays() { Box b = new Box(1); b.arr = new Object[] { 1, "x" }; return b; }
    static <T> Object nothing() { return null; }

    static String returned() { return strings().get(); }
    static Object returnedObject() { return strings().get(); }
    static A returnedAbove() { return bs().get(); }

    static void run(int n) {
        Box<String> s = strings();
        Box<B> b = bs();
        Box<Integer> i = ints();
        Box<Integer> g = good();
        Box<String> r = arrays();
        switch (n) {
            case 0 -> { Object o = s.get(); say("ok"); }
            case 1 -> { String o = s.get(); }
            case 2 -> { A a = b.get(); say("ok"); }
            case 3 -> { b.get().name(); }
            case 4 -> { var v = s.get(); }
            case 5 -> { s.get(); say("ok"); }
            case 6 -> { s.get().hashCode(); }
            case 7 -> { s.get().toString(); }
            case 8 -> { takesObject(s.get()); }
            case 9 -> { takesText(s.get(), noisy("second")); }
            case 10 -> { String t = "a" + s.get(); }
            case 11 -> { String t = "a" + i.get(); say(t); }
            case 12 -> { s.v += "x"; say("ok"); Object o = ((Box) s).v; say((String) o); }
            case 13 -> { boolean q = s.get() == null; say("ok"); }
            case 14 -> { boolean q = s.get() == "x"; say("ok"); }
            case 15 -> { boolean q = s.get() instanceof String; say("ok" + q); }
            case 16 -> { Object o = n == 16 ? s.get() : null; say("ok"); }
            case 17 -> { Object o = switch (n) { default -> s.get(); }; }
            case 18 -> { int k = i.get(); }
            case 19 -> { System.out.println(i.get()); }
            case 20 -> { ((Box) new SBox()).set(1); }
            case 21 -> { ((Box) new Box<String>("")).set(1); say("ok"); }
            case 22 -> { ((Box) new SBox()).set("fine"); say((String) ((Box) new SBox()).get()); }
            case 23 -> { ((Box) new LateBox<String>("")).set(1); }
            case 24 -> { int k = r.arr.length; }
            case 25 -> { String k = r.arr[noisy("index")]; }
            case 26 -> { for (String k : r.arr) say(k); }
            case 27 -> { Object o = r.arr; say("ok"); }
            case 28 -> { Object[] o = r.arr; say("ok"); }
            case 29 -> { String[] o = r.arr; }
            case 30 -> { r.arr[noisy("index")] = "x"; }
            case 31 -> { String o = r.first(); }
            case 32 -> { Object o = r.first(); say("ok"); }
            case 33 -> { String[] o = new String[1]; o[0] = s.get(); }
            case 34 -> { Object[] o = new String[1]; o[0] = s.get(); }
            case 35 -> { Object o = "str"; var q = (Named & Aged) o; }
            case 36 -> { Object o = new OnlyNamed(); var q = (Named & Aged) o; }
            case 37 -> { Object o = new OnlyNamed(); var q = (A & Named & Aged) o; }
            case 38 -> { Object o = new OnlyNamed(); var q = (Comparable & Named & Aged) o; }
            case 39 -> { Object o = new A(); var q = (Named & Aged) o; say(q.name() + q.age()); }
            case 40 -> { Both h = new Both(); h.t = new OnlyNamed(); say(h.name()); h.age(); }
            case 41 -> { Both h = new Both(); h.t = new OnlyNamed(); say(h.named().name()); h.aged(); }
            case 42 -> { Both h = new Both(); h.t = new OnlyNamed(); h.given(); }
            case 43 -> { Both<A> h = new Both(); h.t = new B(); say(h.name() + h.age() + h.given() + h.t.f); }
            case 44 -> { Num<Integer> h = new Num(); ((Num) h).n = 2.5; say("" + h.whole()); int k = h.get(); }
            case 45 -> { Num<Integer> h = new Num(); ((Num) h).n = 2.5; Number k = h.get(); say("ok"); Integer j = h.n; }
            case 46 -> { Num<Integer> h = new Num(); h.n = 3; Num w = h; say("" + w.sum(1.5) + h.sum(4)); }
            case 47 -> { g.v++; g.v += 5; say("" + g.v); say("" + g.v++ + --g.v); i.v++; }
            case 48 -> { i.v += 1; }
            case 49 -> { int k = i.v + 1; }
            case 50 -> { if (i.get() > 3) say("no"); }
            case 51 -> { Box<Boolean> h = new Box("x"); if (h.get()) say("no"); }
            case 52 -> { Box<Boolean> h = new Box("x"); while (!h.v) say("no"); }
            case 53 -> { Box<Integer> h = new Box("x"); int k = -h.v; }
            case 54 -> { Box<Integer> h = new Box("x"); switch (h.get()) { case 1 -> say("no"); default -> say("no"); } }
            case 55 -> { switch (s.get()) { case "x" -> say("no"); default -> say("no"); } }
            case 56 -> { Sink k = new Words(); k.take("a", 1); k.take(2, 2); }
            case 57 -> { Sink k = new Joined(); k.take(1, 1); k.take("a", 2); }
            case 58 -> { Middle k = new Joined(); k.take("a", 1); say("ok"); ((Sink) k).take("a", 2); }
            case 59 -> { Pair<String, Integer> p = new Pair("a", 1); say("" + p.compare(new Pair<String, Integer>("b", 2))); }
            case 60 -> { Pair<String, Integer> p = new Pair("a", 1); p.compare(new Pair("b", "c")); }
            case 61 -> { Comparable c = new Own(); say("" + c.compareTo(new Own())); c.compareTo("x"); }
            case 62 -> { Comparable c = "x"; say("" + c.compareTo("y")); c.compareTo(1); }
            case 63 -> { Comparable c = 5; say("" + c.compareTo(6)); c.compareTo(7L); }
            case 64 -> { String o = (String) i.get().toString(); }
            case 65 -> { Object o = (Object) s.get(); say("ok"); }
            case 66 -> { Object o = (Comparable<String>) s.get(); say("ok"); }
            case 67 -> { many(s.get()); }
            case 68 -> { manyObjects(s.get(), noisy("no")); }
            case 69 -> { String o = s.v = "new"; say(o + s.v); }
            case 70 -> { String[] a = { "x", s.get() }; }
            case 71 -> { Object[] a = { "x", s.get() }; say("ok"); }
            case 72 -> { String o = returned(); }
            case 73 -> { Object o = returnedObject(); say("ok"); }
            case 74 -> { A o = returnedAbove(); say("ok"); }
            case 75 -> { int k = b.get().f; }
            case 76 -> { int k = b.v.g; }
            case 77 -> { b.v.f = noisy("no"); }
            case 78 -> { b.get().f += 2; }
            case 79 -> { String o = yes() ? s.get() : "x"; }
            case 80 -> { int k = (yes() ? s.get() : "x").length(); }
            case 81 -> { int k = yes() ? i.get() : 2; }
            case 82 -> { long k = i.get(); }
            case 83 -> { double k = g.get() * 2 + g.v; say("" + k); }
            case 84 -> { int k = i.get() > 1 ? 1 : 2; }
            case 85 -> { do { say("once"); } while (i.v == 1); }
            case 86 -> { Object o = new Box<String>("a"); }
            case 87 -> { String o = switch (n) { case 87: yield s.get(); default: yield "x"; }; }
            case 88 -> { int[] k = { 1, 2 }; say("" + k[i.get()]); }
            case 89 -> { int[] k = new int[i.get()]; }
            case 90 -> { Box<int[]> h = new Box("x"); int k = h.get()[noisy("no")]; }
            case 91 -> { Box<int[]> h = new Box(new int[] { 5, 6 }); h.get()[1]++; h.v[0] += 4; say("" + h.v[0] + h.get()[1]); }
            case 92 -> { Box<String[]> h = new Box(new String[] { "a" }); h.v[0] += "b"; say(h.v[0]); ((Box) h).v = new Object[] { "a" }; h.v[0] += "b"; }
            case 93 -> { boolean q = i.get() == 1; }
            case 94 -> { boolean q = i.get() == g.get(); say("ok" + q); }
            case 95 -> { boolean q = s.get().equals("x"); }
            case 96 -> { Object o = s.swap("t"); say("ok"); String t = s.swap("u"); say(t); }
            case 97 -> { Object o = s.v = "a"; Object p = s; say("" + o); }
            case 98 -> { String[] o = arrays().arr.clone(); }
            case 99 -> { Object o = (n > 5 ? b : null).get(); say("ok"); ((n > 5 ? b : null).get()).self(); }
            default -> say("none");
        }
    }
    public static void main(String[] args) { run(Integer.parseInt(args[0])); }
}
