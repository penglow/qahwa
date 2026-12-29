import java.util.*;
import java.util.function.*;

class BadDeferredOverloads {
    static <A> A first(List<A> xs) { return null; }
    static <A, B> Function<A, B> fn(Function<A, B> f) { return f; }
    static void take(int i, Object j) {}
    static void var(Object... x) {}
    static void k(Object x, Integer i) {}
    static void k(Integer i, Object x) {}
    void test() {
        take(first(1), fn(x -> fn(x -> "x")));
        var(first(1), fn(x -> fn(x -> "x")));
        k(first(1), fn(x -> fn(x -> "x")));
    }
}
