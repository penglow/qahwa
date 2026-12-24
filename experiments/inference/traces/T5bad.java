import java.util.*;
class T5bad {
    static <T> void same(List<T> a, List<T> b) { }
    static <T> void move(List<T> l, T t) { }
    static <T> void deep(List<List<T>> l) { }
    static void test(List<?> x, List<?> y, List<List<?>> z) {
        same(x, y);                 // two captures: no T
        same(x, x);                 // each use captures again: still two captures
        x.add(x.get(0));            // ditto
        move(x, x.get(0));
        deep(z);                    // capture does not reach inside
    }
}
