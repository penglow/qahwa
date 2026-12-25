/** JLS 4.5.1, 5.1.10: wildcards, containment, capture. */
class Wildcards {
    static class Cell<T> {
        T v;
        Cell(T v) { this.v = v; }
        T get() { return v; }
        void put(T x) { v = x; }
        <U extends T> void putAll(Cell<U> from) { v = from.v; }
    }
    static double sum(Cell<? extends Number> a, Cell<? extends Number> b) { return a.get().doubleValue() + b.v.intValue(); }
    static void fill(Cell<? super Integer> c) { c.put(42); Object o = c.get(); System.out.println(o); }
    static <T> void copy(Cell<? super T> to, Cell<? extends T> from) { to.put(from.get()); }
    static void again(Cell<?> c) { capture(c); }
    private static <T> void capture(Cell<T> c) { T t = c.get(); c.put(null); System.out.println(c.get()); c.put(t); }
    static Cell<? extends Comparable<?>> either(boolean b) { return b ? new Cell<>(1) : new Cell<>("s"); }
    static <T extends Comparable<? super T>> boolean less(Cell<T> a, Cell<? extends T> b) { return a.v.compareTo(b.v) < 0; }

    public static void main(String[] args) {
        Cell<Integer> i = new Cell<>(3);
        Cell<Double> d = new Cell<>(2.5);
        System.out.println(sum(i, d));
        Cell<Object> o = new Cell<>("old");
        Cell<Number> n = new Cell<>(0);
        fill(o);
        fill(n);
        fill(i);
        copy(o, i);
        copy(n, d);
        System.out.println(o.v + " " + n.v);
        Wildcards.<Number>copy(o, n);
        again(d);
        System.out.println(d.v + " " + o.v);
        Cell<?> any = i;
        Cell<? extends Number> num = i;
        any = num;
        num = d;
        Number x = num.get();
        System.out.println(any.get() + " " + x + " " + any.v.hashCode());
        System.out.println(either(true).get() + " " + either(false).v);
        o.putAll(i);
        n.<Double>putAll(d);
        System.out.println(o.v + " " + n.v + " " + less(i, new Cell<>(50)));
        Cell<? extends Cell<? extends Number>> nested = new Cell<>(num);
        System.out.println(nested.get().get().longValue());
        Cell<? super Number> sup = o;
        sup.put(7L);
        sup.put(null);
        System.out.println(o.v);
    }
}
