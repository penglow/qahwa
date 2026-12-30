// JLS 15.12.4.2, 4.6: the varargs array has the erasure of the inferred type, not of the bound.
class VarargsErasure {
    interface A { String a(); }
    interface B { String b(); }
    static class Base { }
    static class P extends Base implements A, B { public String a() { return "pa"; } public String b() { return "pb"; } }
    static class Q extends Base implements A, B { public String a() { return "qa"; } public String b() { return "qb"; } }
    @SafeVarargs static <T extends A> T[] arr(T... xs) { return xs; }
    public static void main(String[] args) {
        var b = arr(new P(), new Q());
        System.out.println(b.getClass().getName());
        System.out.println(b[0].a() + b[1].b());
    }
}
