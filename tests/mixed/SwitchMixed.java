// JLS 15.28: switch expressions and conditionals with a mixed type as receiver and argument.
class SwitchMixed {
    interface A { String a(); }
    interface B { String b(); }
    static class X implements A, B { public String a() { return "xa"; } public String b() { return "xb"; } }
    static class Y implements A, B { public String a() { return "ya"; } public String b() { return "yb"; } }
    static String take(Object o) { return "obj"; }
    static String take(A a) { return "A" + a.a(); }
    public static void main(String[] args) {
        for (int k = 0; k < 2; k++) {
            var v = switch (k) { case 0 -> new X(); default -> new Y(); };
            System.out.println(v.a() + v.b() + " " + v.getClass().getSimpleName());
            System.out.println((switch (k) { case 0 -> new X(); default -> new Y(); }).a());
            System.out.println(take(switch (k) { case 0 -> new X(); default -> new Y(); }));
            System.out.println(take(k == 0 ? new X() : new Y()));
        }
        boolean f = args.length == 0;
        var m = f ? (A & B) new X() : (A & B) new Y();
        System.out.println(switch (m instanceof X ? 0 : 1) { case 0 -> m.a(); default -> m.b(); });
        System.out.println((f ? new X() : (A & B) new Y()) instanceof B);
    }
}
