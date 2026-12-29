import java.util.*;
import java.util.function.*;

class BadNestedOrder {
    static <A> A first(List<A> xs) { return null; }
    static <A, B> Function<A, B> fn(Function<A, B> f) { return f; }
    static void take(int i, int j) {}
    void test() {
        take(first(1), fn(x -> fn(x -> "x")));
        take(first(1), fn(x -> missing));
        take(first(1), fn(x -> fn(x -> missing)));
    }
}
