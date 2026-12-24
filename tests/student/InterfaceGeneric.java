// Uses: generic interface, Iterator, anonymous class, lambdas
import java.util.*;
public class InterfaceGeneric {
    interface Visitor<R> { R visit(int depth, String s); }
    static <R> List<R> walk(String[] xs, Visitor<R> v) {
        List<R> out = new ArrayList<>();
        for (int i = 0; i < xs.length; i++) out.add(v.visit(i, xs[i]));
        return out;
    }
    static class Range implements Iterable<Integer> {
        final int lo, hi;
        Range(int lo, int hi) { this.lo = lo; this.hi = hi; }
        public Iterator<Integer> iterator() {
            return new Iterator<>() {
                int i = lo;
                public boolean hasNext() { return i < hi; }
                public Integer next() {
                    if (!hasNext()) throw new NoSuchElementException("done");
                    return i++;
                }
            };
        }
    }
    public static void main(String[] args) {
        String[] xs = {"alpha", "beta", "gamma"};
        System.out.println(walk(xs, (d, s) -> d + s.substring(0, 2)));
        System.out.println(walk(xs, (d, s) -> s.length() * d));
        for (int i : new Range(3, 7)) System.out.print(i);
        System.out.println();
        Iterator<Integer> it = new Range(0, 1).iterator();
        System.out.println(it.next());
        try { it.next(); } catch (NoSuchElementException e) { System.out.println(e.getMessage()); }
    }
}
