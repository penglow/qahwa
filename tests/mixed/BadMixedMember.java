// JLS 15.12.1: a member of neither part is not a member of the intersection.
class BadMixedMember {
    interface A { String a(); }
    interface B { String b(); }
    static class X implements A, B { public String a() { return "xa"; } public String b() { return "xb"; } }
    static class Y implements A, B { public String a() { return "ya"; } public String b() { return "yb"; } }
    public static void main(String[] args) {
        boolean f = args.length == 0;
        var x = f ? new X() : new Y();
        System.out.println(x.c());
    }
}
