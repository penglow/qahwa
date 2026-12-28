import java.util.function.*;
class IntersectionCasts {
    interface M {} interface N {}
    static class X implements M, N {} static class Y implements M {}
    static void t(M m) { try { Object o = (M & N) m; System.out.println("ok"); } catch (ClassCastException e) { System.out.println(e.getMessage().substring(0, 20)); } }
    static <T extends Comparable<T> & java.io.Serializable> T pick(T a, T b) { return a.compareTo(b) > 0 ? a : b; }
    interface Two<T extends Number & Comparable<T>> { T f(T a); }
    public static void main(String[] args) {
        t(new X()); t(new Y());
        Two<Integer> w = x -> x + 1;
        System.out.println(w.f(3));
        BinaryOperator<Integer> b = IntersectionCasts::pick;
        System.out.println(b.apply(3, 4));
        Two<Long> v = Long::valueOf;
        System.out.println(v.f(3L));
    }
}
