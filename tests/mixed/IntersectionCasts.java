// JLS 5.5, 15.16: casts to intersection types check every part, later parts first.
class IntersectionCasts {
    interface A { String a(); }
    interface B { String b(); }
    static class X implements A, B { public String a() { return "xa"; } public String b() { return "xb"; } }
    static class Y implements A { public String a() { return "ya"; } }
    static class W implements B { public String b() { return "wb"; } }
    public static void main(String[] args) {
        Object o = new X();
        var m = (A & B) o;
        System.out.println(m.a() + m.b());
        A a = new X();
        System.out.println(((A & B) a).b());
        Object y = new Y();
        try {
            var bad = (A & B) y;
            System.out.println(bad);
        } catch (ClassCastException e) {
            System.out.println("first " + e.getMessage());
        }
        Object w = new W();
        try {
            var bad = (A & B) w;
            System.out.println(bad);
        } catch (ClassCastException e) {
            System.out.println("second " + e.getMessage());
        }
        var n = (A & B) null;
        System.out.println(n);
        System.out.println(y instanceof B);
        System.out.println(o instanceof B);
        System.out.println(m instanceof X);
    }
}
