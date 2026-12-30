public class RecordCompactCtorEdge {
    record Clamped(int lo, int hi, String label) {
        Clamped {
            if (lo > hi) { int t = lo; lo = hi; hi = t; }
            label = label == null ? "none" : label.trim();
        }
        Clamped(int single) {
            this(single, single, "single");
        }
    }

    record VarGen<T>(T head, T... tail) {
        VarGen {
            if (head == null) throw new IllegalArgumentException("head null");
            if (tail == null) throw new IllegalArgumentException("tail null");
        }
    }

    record Canonical(int a, double b) {
        Canonical(int a, double b) {
            this.a = a * 2;
            this.b = Double.isNaN(b) ? 0.0 : b;
        }
    }

    public static void main(String[] args) {
        System.out.println(new Clamped(10, 2, "  hi  "));
        System.out.println(new Clamped(5, 8, null));
        System.out.println(new Clamped(7));
        VarGen<String> vg = new VarGen<>("a", "b", "c");
        System.out.println(vg.head() + ":" + vg.tail().length);
        VarGen<Integer> vg0 = new VarGen<>(1);
        System.out.println(vg0.head() + ":" + vg0.tail().length);
        try { new VarGen<String>(null); }
        catch (IllegalArgumentException e) { System.out.println("ex1=" + e.getMessage()); }
        try { new VarGen<>("a", (String[]) null); }
        catch (IllegalArgumentException e) { System.out.println("ex2=" + e.getMessage()); }
        System.out.println(new Canonical(3, Double.NaN));
        System.out.println(new Canonical(3, 1.5));
    }
}
