// Uses: generic records and methods, bounded types
import java.util.*;
public class GenericPair {
    record Pair<A, B>(A first, B second) {
        Pair<B, A> swap() { return new Pair<>(second, first); }
    }
    static <T extends Comparable<T>> T largest(List<T> xs) {
        T best = xs.get(0);
        for (T x : xs) if (x.compareTo(best) > 0) best = x;
        return best;
    }
    static <T> void swap(T[] a, int i, int j) {
        T t = a[i];
        a[i] = a[j];
        a[j] = t;
    }
    public static void main(String[] args) {
        Pair<String, Integer> p = new Pair<>("age", 19);
        System.out.println(p);
        System.out.println(p.swap());
        int n = p.second() + 1;
        System.out.println(n);
        System.out.println(largest(Arrays.asList(3, 11, 7)));
        System.out.println(largest(Arrays.asList("pear", "fig", "plum")));
        String[] w = {"a", "b", "c"};
        swap(w, 0, 2);
        System.out.println(String.join("", w));
        System.out.println(new Pair<>(p, p.swap()));
    }
}
