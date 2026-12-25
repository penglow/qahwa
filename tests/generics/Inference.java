/** JLS 18: bounds from arguments, from the target, and from calls inside calls. */
class Inference {
    static class Chain<T> {
        final T head; final Chain<T> tail;
        Chain(T head, Chain<T> tail) { this.head = head; this.tail = tail; }
        static <T> Chain<T> end() { return null; }
        static <T> Chain<T> cons(T h, Chain<T> t) { return new Chain<>(h, t); }
        static <T> Chain<T> join(Chain<? extends T> a, Chain<? extends T> b) { return a == null ? copy(b) : new Chain<>(a.head, join(a.tail, b)); }
        static <T> Chain<T> copy(Chain<? extends T> a) { return a == null ? end() : cons(a.head, copy(a.tail)); }
        @SafeVarargs static <T> Chain<T> of(T... all) { Chain<T> c = null; for (int i = all.length; i-- > 0; ) c = new Chain<>(all[i], c); return c; }
        public String toString() { String s = ""; for (Chain<T> c = this; c != null; c = c.tail) s += c.head + " "; return s; }
    }
    interface Fun<A, B> { B on(A a); }
    static class Len implements Fun<String, Integer> { public Integer on(String s) { return s.length(); } }
    static <A, B> Chain<B> map(Chain<A> c, Fun<? super A, ? extends B> f) { return c == null ? null : new Chain<>(f.on(c.head), map(c.tail, f)); }
    static <T extends Comparable<? super T>> T max(Chain<? extends T> c) {
        T best = c.head;
        for (Chain<? extends T> x = c.tail; x != null; x = x.tail) if (x.head.compareTo(best) > 0) best = x.head;
        return best;
    }
    static <K, V extends Comparable<V>> K best(K a, V x, K b, V y) { return x.compareTo(y) > 0 ? a : b; }

    public static void main(String[] args) {
        Chain<Integer> c = Chain.cons(1, Chain.cons(2, Chain.end()));
        Chain<Number> n = Chain.cons(1, Chain.cons(2.5, Chain.end()));
        Chain<Object> o = Chain.join(c, Chain.of("a", "b"));
        System.out.println(c + "| " + n + "| " + o);
        System.out.println(max(c) + max(Chain.of(4, 9, 2)) + " " + max(Chain.of("b", "c", "a")));
        int total = 0;
        for (Chain<Integer> x = map(Chain.of("one", "three"), new Len()); x != null; x = x.tail) total += x.head;
        System.out.println(total);
        Chain<? extends Number> w = Chain.join(c, n);
        System.out.println(w.head.intValue() + w.tail.head.intValue());
        Chain<Chain<String>> d = Chain.of(Chain.of("x"), Chain.of("y", "z"));
        System.out.println(d.tail.head.tail.head.length() + " " + best("p", 1, "q", 2) + best('p', "b", 'q', "a"));
        System.out.println(new Chain<>("k", new Chain<>("l", null)).tail.head.charAt(0));
        Chain<Long> l = new Chain<>(1L, Chain.end());
        long v = l.head + max(new Chain<>(5L, l));
        System.out.println(v);
        System.out.println(Chain.<Object>of(1, "x").tail.head);
        var m = Chain.of(1, 2.0).head;
        System.out.println(m.doubleValue());
    }
}
