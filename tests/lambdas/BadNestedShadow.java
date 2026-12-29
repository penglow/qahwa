import java.util.*;
import java.util.function.*;

class BadNestedShadow {
    static <A, B> Function<A, B> fn(Function<A, B> f) { return f; }
    void test(List<String> list) {
        String s = fn(x -> list.stream().map(x -> 'c').toList());
        String t = fn(x -> list.stream().map(x -> typo).toList());
    }
}
