// JLS 4.4, 4.9, 18.4: type variables with several bounds and intersection inference.
class TypeVarBounds {
    interface A { String a(); }
    interface B { String b(); }
    static class Base { String base() { return "base"; } }
    static class X extends Base implements A, B { public String a() { return "xa"; } public String b() { return "xb"; } }
    static class Y extends Base implements A, B { public String a() { return "ya"; } public String b() { return "yb"; } }
    static <T extends A & B> T id(T t) { return t; }
    static <T extends Base & A & B> T both(T t) { return t; }
    static <T extends A & B> String show(T t) { return t.a() + t.b(); }
    public static void main(String[] args) {
        boolean f = args.length == 0;
        X x = new X(); Y y = new Y();
        System.out.println(id(x).a() + id(y).b());
        System.out.println(show(f ? x : y));
        System.out.println(both(x).base() + both(y).a());
        var c = id(f ? new X() : new Y());
        System.out.println(c.a() + c.b() + c.base());
        var d = id(f ? new Y() : new X());
        System.out.println(d.getClass().getSimpleName());
        var list = java.util.List.of(id(x), id(y));
        System.out.println(list.get(0).a() + list.get(1).b());
    }
}
