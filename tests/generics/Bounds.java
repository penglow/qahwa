/** JLS 4.4, 4.9: bounds, several bounds, recursive bounds; members come from all of them. */
class Bounds {
    interface Named { String name(); default String loud() { return name() + "!"; } }
    interface Sized { int size(); }
    static class Thing implements Named, Sized, Comparable<Thing> {
        final String name;
        Thing(String name) { this.name = name; }
        public String name() { return name; }
        public int size() { return name.length(); }
        public int compareTo(Thing o) { return size() - o.size(); }
    }
    static class Big extends Thing { Big(String n) { super(n); } public int size() { return 100 + super.size(); } }
    static class Shelf<T extends Thing & Named & Sized> {
        T best;
        void add(T t) { if (best == null || t.compareTo(best) > 0) best = t; }
        String show() { return best.loud() + best.size() + best.name; }
    }
    static <T extends Named & Sized> String both(T t) { return t.name() + t.size(); }
    static <T extends Object & Comparable<? super T>> T max(T a, T b) { return a.compareTo(b) > 0 ? a : b; }
    static <S extends Named, T extends S> Named up(T t) { S s = t; return s; }
    static abstract class Node<N extends Node<N>> {
        N next;
        abstract N self();
        N link(N to) { next = to; return self(); }
        int length() { int n = 0; for (Node<N> x = this; x != null; x = x.next) n++; return n; }
    }
    static class Real extends Node<Real> { int v = 3; Real self() { return this; } }

    public static void main(String[] args) {
        Shelf<Thing> s = new Shelf<>();
        s.add(new Thing("ab"));
        s.add(new Big("c"));
        s.add(new Thing("abcdef"));
        System.out.println(s.show());
        Shelf<Big> b = new Shelf<>();
        b.add(new Big("zz"));
        Big big = b.best;
        System.out.println(both(big) + " " + both(new Thing("t")) + " " + max(big, new Big("y")).name + " " + max(big, new Thing("y")).name);
        System.out.println(up(big).loud());
        Real r = new Real();
        System.out.println(r.link(new Real()).link(new Real().link(new Real())).next.length() + " " + r.next.next.v + r.length());
    }
}
