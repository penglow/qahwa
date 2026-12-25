/** JLS 15.25, 18: conditionals and switches with generic calls and diamonds in them. */
class Conditionals {
    static class Cell<T> { T v; Cell() { } Cell(T v) { this.v = v; } T get() { return v; } public String toString() { return "<" + v + ">"; } }
    static <T> T id(T t) { return t; }
    static <T> Cell<T> empty() { return new Cell<>(); }
    static <T> Cell<T> of(T t) { return new Cell<>(t); }
    static <T> T pick(T a, T b, boolean x) { return x ? a : b; }
    static boolean yes = true;
    public static void main(String[] args) {
        Cell<Integer> a = yes ? new Cell<>() : of(1);
        Cell<Number> b = yes ? of(5) : empty();
        System.out.println(a + " " + b.get().intValue());
        Integer none = null;
        Integer kept = yes ? id(none) : 0;
        System.out.println(kept);
        Cell<String> c = switch (args.length) { case 0 -> of("s"); case 1 -> new Cell<>(); default -> empty(); };
        System.out.println(c.get().length());
        var d = yes ? 1 : "x";
        System.out.println(d);
        var e = yes ? new Cell<>(1) : new Cell<>("t");
        System.out.println(e.get());
        Comparable<?> f = pick(1, "x", false);
        System.out.println(f);
        Object g = pick(yes ? 1 : 2.0, id('c'), yes);
        System.out.println(g);
        System.out.println(id(yes ? "a" : null).length());
        long h = yes ? id(3) : 4L;
        System.out.println(h);
        if (id(true)) System.out.println("if");
        boolean t = id(false) || id(yes);
        System.out.println(t ? id(7) : id(8));
        int size = (yes ? of("abc") : of("d")).get().length();
        System.out.println(size);
    }
}
