import java.util.*;

class BadNestedResults {
    static <A> List<A> li(A x) { return null; }
    static <A> A first(List<A> xs) { return null; }
    static void s(String x) {}
    void test() {
        s(li(typo));
        String x = new ArrayList<>(first(1.5));
    }
}
