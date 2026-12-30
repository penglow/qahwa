// JLS 4.10.4: var takes the least upper bound, an intersection type that has no written name.
class VarMixed {
    interface A { String a(); }
    interface B { String b(); }
    static class X implements A, B { public String a() { return "xa"; } public String b() { return "xb"; } }
    static class Y implements A, B { public String a() { return "ya"; } public String b() { return "yb"; } }
    static String show(A a) { return "A:" + a.a(); }
    static String show(B b) { return "B:" + b.b(); }
    public static void main(String[] args) {
        boolean f = args.length == 0;
        var x = f ? new X() : new Y();
        System.out.println(x.a() + x.b() + " " + x.getClass().getSimpleName());
        x = new Y();
        System.out.println(x.a() + x.b());
        A a = x;
        B b = x;
        System.out.println(show(a) + " " + show(b) + " " + x.hashCode() * 0);
    }
}
