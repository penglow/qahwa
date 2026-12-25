import java.util.Iterator;
import java.util.NoSuchElementException;

/** JLS 14.14.2: `for` over an `Iterable` that the program wrote. */
class OwnIterable {
    static class Range implements Iterable<Integer> {
        final int from, to;
        Range(int from, int to) { this.from = from; this.to = to; }
        public Iterator<Integer> iterator() {
            System.out.print("start ");
            return new Iterator<>() {
                int at = from;
                public boolean hasNext() { return at < to; }
                public Integer next() { return at++; }
            };
        }
    }
    static class Words implements Iterable<String>, Iterator<String> {
        int left = 3;
        public Words iterator() { return this; }
        public boolean hasNext() { return left > 0; }
        public String next() { return "w" + left--; }
    }
    static class Tree<T extends Comparable<T>> implements Iterable<T> {
        T v; Tree<T> l, r;
        Tree(T v) { this.v = v; }
        void add(T x) { if (x.compareTo(v) < 0) { if (l == null) l = new Tree<>(x); else l.add(x); } else if (r == null) r = new Tree<>(x); else r.add(x); }
        public Iterator<T> iterator() {
            java.util.ArrayList<T> all = new java.util.ArrayList<>();
            fill(all);
            return all.iterator();
        }
        private void fill(java.util.List<? super T> to) { if (l != null) l.fill(to); to.add(v); if (r != null) r.fill(to); }
    }
    static <T extends Iterable<? extends Number>> double sum(T all) { double s = 0; for (Number n : all) s += n.doubleValue(); return s; }

    public static void main(String[] args) {
        int sum = 0;
        for (int x : new Range(1, 5)) { if (x == 2) continue; sum += x; }
        System.out.println(sum);
        for (long x : new Range(7, 9)) System.out.print(x + " ");
        for (Object x : new Range(1, 3)) System.out.print(x + " ");
        for (String s : new Words()) { if (s.equals("w1")) break; System.out.print(s + " "); }
        for (var s : new Words()) System.out.print(s.length());
        System.out.println();
        Tree<String> t = new Tree<>("m");
        for (String s : "q c x a n".split(" ")) t.add(s);
        for (String s : t) System.out.print(s + " ");
        System.out.println(sum(new Range(0, 4)));
        Iterable<?> any = t;
        for (Object o : any) { System.out.println(o); break; }
        outer:
        for (int a : new Range(0, 3)) for (int b : new Range(0, 3)) { if (b == 1) continue outer; if (a == 2) break outer; System.out.print(a + "" + b + " "); }
        System.out.println();
    }
}
