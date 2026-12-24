// The types of the arguments choose the method when the program is compiled (JLS 15.12.2).
class OverloadsOnObjects {
    static class A { }
    static class B extends A { }
    static class C extends B { }
    static String f(Object o) { return "Object"; }
    static String f(A a) { return "A"; }
    static String f(B b) { return "B"; }
    static String g(A a, B b) { return "A,B"; }
    static String g(A a, A b) { return "A,A"; }
    static String h(Object o) { return "Object"; }
    static String h(String s) { return "String"; }
    static String k(Object o) { return "Object"; }
    static String k(int[] a) { return "int[]"; }
    static String k(char c) { return "char"; }
    static String k(long c) { return "long"; }

    public static void main(String[] args) {
        A a = new C();
        System.out.println(f(a));
        System.out.println(f(new C()));
        System.out.println(f("x"));
        System.out.println(g(new C(), new C()));
        System.out.println(g(new C(), a));
        System.out.println(h(null));
        System.out.println(h((Object) "s"));
        System.out.println(k(new int[0]));
        System.out.println(k(new long[0]));
        System.out.println(k('c'));
        System.out.println(k(1));
    }
}
