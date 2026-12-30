// JLS 15.25, 15.12.2, 18.5.2: conditionals and switches as poly expressions in calls and assignments.
class PolyContext {
    interface A { String a(); }
    interface B { String b(); }
    static class X implements A, B { public String a() { return "xa"; } public String b() { return "xb"; } }
    static class Y implements A, B { public String a() { return "ya"; } public String b() { return "yb"; } }
    static String m(Object o) { return "obj"; }
    static String m(A a) { return "A" + a.a(); }
    static String n(Object o) { return "obj"; }
    static String n(B b) { return "B" + b.b(); }
    static String num(Object o) { return "obj"; }
    static String num(Number x) { return "num"; }
    public static void main(String[] args) {
        boolean f = args.length == 0;
        System.out.println(m(f ? 1 : "s"));
        System.out.println(m(f ? new X() : new Y()));
        System.out.println(n(f ? new X() : new Y()));
        System.out.println(num(f ? 1 : 2.0));
        Object o = f ? 1 : "s";
        System.out.println(o.getClass().getSimpleName());
        Object v = switch (f ? 1 : 0) { case 0 -> new X(); default -> new Y(); };
        System.out.println(v.getClass().getSimpleName());
    }
}
