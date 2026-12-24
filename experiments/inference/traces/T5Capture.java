import java.util.*;
import java.util.function.*;

class T5Capture {
    static <T> void swapHelper(List<T> l, int i, int j) { l.set(i, l.set(j, l.get(i))); }
    static void swap(List<?> l, int i, int j) { swapHelper(l, i, j); }
    static <T> List<T> copy(List<T> l) { return l; }
    static <T> T one(List<T> l) { return null; }
    static <T> List<List<T>> nest(List<T> l) { return null; }
    static <K extends Comparable<K>> K key(Map<K, ?> m) { return null; }
    static class Self<T extends Comparable<T>> { T get() { return null; } }

    static void test(List<?> any, List<? extends Number> num, List<? super Integer> sup, Map<? extends Comparable<?>, ?> m,
                     Self<?> self) {
        swapHelper(any, 0, 1);
        var a = copy(num);
        var b = one(num);
        var c = one(sup);
        var d = nest(num);
        var e = num.get(0);
        List<? extends Number> f = copy(num);
        var g = num.getClass();
        var h = self.get();
        Supplier<? extends Number> s = () -> 1;
        num.forEach(x -> x.intValue());
    }
}
