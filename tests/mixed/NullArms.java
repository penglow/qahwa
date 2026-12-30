// JLS 15.25: a null arm leaves the other reference type or boxes a primitive.
class NullArms {
    interface A { String a(); }
    static class X implements A { public String a() { return "xa"; } }
    public static void main(String[] args) {
        boolean f = args.length == 0;
        var x = f ? null : new X();
        System.out.println(x == null ? "null" : x.a());
        var y = f ? new X() : null;
        System.out.println(y == null ? "null" : y.a());
        var z = f ? null : "text";
        System.out.println(z == null ? "null" : z);
        var w = f ? null : 5;
        System.out.println(w == null ? "null" : w + 1);
        Object o = f ? null : null;
        System.out.println(o);
        try {
            int n = f ? 1 : null;
            System.out.println(n);
        } catch (NullPointerException e) {
            System.out.println("npe " + e.getMessage());
        }
        var m = f ? null : (A) new X();
        System.out.println(m == null ? "null" : m.a());
        try {
            A bad = f ? null : new X();
            var mixed = (A & java.io.Serializable) null;
            System.out.println(mixed == null ? bad.a() : "x");
        } catch (NullPointerException e) {
            System.out.println("npe2 " + e.getMessage());
        }
    }
}
