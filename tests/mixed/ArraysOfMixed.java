// JLS 15.10, 15.12.4.2: arrays whose component type is an intersection and their runtime class.
import java.util.*;
class ArraysOfMixed {
    interface A { String a(); }
    interface B { String b(); }
    static class X implements A, B { public String a() { return "xa"; } public String b() { return "xb"; } }
    static class Y implements A, B { public String a() { return "ya"; } public String b() { return "yb"; } }
    static class W implements A { public String a() { return "wa"; } }
    static class Base { }
    static class P extends Base implements A { public String a() { return "pa"; } }
    static class Q extends Base implements A { public String a() { return "qa"; } }
    @SafeVarargs static <T> T[] arr(T... xs) { return xs; }
    @SafeVarargs static <T extends A> T[] arrA(T... xs) { return xs; }
    public static void main(String[] args) {
        var xs = arr(new X(), new Y());
        System.out.println(xs.getClass().getName() + " " + xs.length);
        System.out.println(xs[0].a() + xs[1].b());
        A[] as = xs;
        System.out.println(as.length);
        var ys = arrA(new P(), new Q());
        System.out.println(ys.getClass().getName() + " " + ys[0].a());
        Object[] raw = xs;
        raw[0] = new W();
        System.out.println(xs[0].a());
        try {
            System.out.println(xs[0].b());
        } catch (ClassCastException e) {
            System.out.println("cc " + e.getMessage());
        }
        var zs = new A[] {new X(), new W()};
        System.out.println(zs.length + " " + zs[1].a());
    }
}
