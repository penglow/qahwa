// JLS 18.4: a type argument must satisfy every bound of its variable.
class BadMixedInference {
    interface A { String a(); }
    interface B { String b(); }
    static class X implements A, B { public String a() { return "xa"; } public String b() { return "xb"; } }
    static <T extends A & B> T id(T t) { return t; }
    public static void main(String[] args) {
        boolean f = args.length == 0;
        var x = id(f ? new X() : "not");
        System.out.println(x);
    }
}
