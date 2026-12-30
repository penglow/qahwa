// JLS 4.10.4, 15.25 with records and enums that share interfaces.
class RecordsEnumsMixed {
    interface Named { String label(); }
    interface Sized { int size(); }
    record R(String label, int size) implements Named, Sized { }
    record S(String label, int size) implements Named, Sized { }
    enum E implements Named, Sized {
        SMALL("small", 1), BIG("big", 2);
        final String n; final int k;
        E(String n, int k) { this.n = n; this.k = k; }
        public String label() { return n; } public int size() { return k; }
    }
    sealed interface Shape permits Circle, Box {}
    record Circle(int r) implements Shape {}
    record Box(int w, int h) implements Shape {}
    public static void main(String[] args) {
        boolean f = args.length == 0;
        var r = f ? new R("r", 1) : new S("s", 2);
        System.out.println(r.label() + r.size() + " " + r.getClass().getSimpleName());
        var e = f ? E.SMALL : E.BIG;
        System.out.println(e.label() + e.size() + e.ordinal());
        var re = f ? new R("r", 1) : E.BIG;
        System.out.println(re.label());
        Named n = r;
        System.out.println(n.label() + " " + r.equals(new R(r.label(), r.size())));
        System.out.println(f ? new R("a", 1) : new S("b", 2));
        var sh = f ? new Circle(2) : new Box(1, 3);
        System.out.println(switch (sh) { case Circle c -> "C" + c.r(); case Box b -> "B" + b.w() * b.h(); });
        System.out.println(f ? E.SMALL : new R("z", 9));
    }
}
