// The order and number of accessor calls during record pattern matching (JLS 14.30.2).
class RecordPatternOrder {
    static StringBuilder log = new StringBuilder();

    record P(String name, int x, Integer box, P next) {
        public String name() { log.append("P.name "); return name; }
        public int x() { log.append("P.x "); return x; }
        public Integer box() { log.append("P.box "); return box; }
        public P next() { log.append("P.next "); return next; }
    }
    record I(Object x) { public Object x() { log.append("I.x "); return x; } }
    record B(Object a, I i, Object c) {
        public Object a() { log.append("B.a "); return a; }
        public I i() { log.append("B.i "); return i; }
        public Object c() { log.append("B.c "); return c; }
    }
    record A(Object a, Object b, Object c) {
        public Object a() { log.append("A.a "); return a; }
        public Object b() { log.append("A.b "); return b; }
        public Object c() { log.append("A.c "); return c; }
    }
    record Thrower(Object a, Object b) {
        public Object a() { log.append("T.a "); throw new IllegalStateException("first"); }
        public Object b() { log.append("T.b "); return b; }
    }

    static void show(String label, boolean result) {
        System.out.println(label + " = " + result + " [" + log + "]");
        log.setLength(0);
    }

    public static void main(String[] args) {
        P leaf = new P("leaf", 1, null, null);
        P p = new P("root", 2, Integer.valueOf(7), leaf);
        show("p var", p instanceof P(var a, var b, var c, var d));
        show("p underscore", p instanceof P(_, _, _, _));
        show("p typed", p instanceof P(String a, int b, Integer c, P d));
        show("p nested typed", p instanceof P(String a, int b, Integer c, P(String e, int f, Integer g, P h)));
        show("p null", null instanceof P(var a, var b, var c, var d));
        Object text = "text";
        show("p wrong type", text instanceof P(var a, var b, var c, var d));
        show("p null next", new P("root", 2, 7, null) instanceof P(String a, int b, Integer c, P d));
        show("p null next record", new P("root", 2, 7, null) instanceof P(String a, int b, Integer c, P(_, _, _, _)));
        show("A first fails", new A("s", "s", "s") instanceof A(String a, Integer b, String c));
        show("A second fails", new A("s", "s", "s") instanceof A(String a, String b, Integer c));
        show("A all pass", new A("s", "s", "s") instanceof A(String a, String b, String c));
        show("B all pass", new B("s", new I("s"), "s") instanceof B(String a, I(String x), String c));
        show("B c fails", new B("s", new I("s"), "s") instanceof B(String a, I(Object x), Integer c));
        show("B inner fails", new B("s", new I("s"), "s") instanceof B(String a, I(Integer x), String c));
        show("B null inner", new B("s", null, "s") instanceof B(String a, I(Object x), String c));
        show("B empty inner", new B("s", new I("s"), "s") instanceof B(_, I(_), _));
        show("A short circuit", new A(null, "s", "s") instanceof A(String a, String b, String c));
        try {
            log.setLength(0);
            boolean r = new Thrower(1, 2) instanceof Thrower(_, _);
            show("thrower no", r);
        } catch (MatchException e) {
            System.out.println("thrower caught " + e.getMessage() + " [" + log + "]");
            log.setLength(0);
        }
        try {
            log.setLength(0);
            boolean r = new Thrower(1, 2) instanceof Thrower(String a, var b);
            show("thrower mismatch", r);
        } catch (MatchException e) {
            System.out.println("thrower mismatch caught [" + log + "]");
            log.setLength(0);
        }
        show("same in &&", p instanceof P(String a, int b, _, _) && p instanceof P(_, int b2, Integer c, _));
        show("evaluated twice", p instanceof P(var a, var b, var c, var d) || p instanceof P(var e, var f, var g, var h));
    }
}
