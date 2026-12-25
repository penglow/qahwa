/** JLS 8.4.4, 8.8.4, 15.12: generic methods and constructors, explicit and inferred type arguments. */
class Methods {
    final String kind;
    <T extends Number> Methods(T value) { kind = "number " + value.intValue(); }
    Methods(String s) { kind = "string " + s; }

    static <T> T id(T x) { return x; }
    static <T> T first(T a, T b) { return a; }
    static <T extends Comparable<T>> T max(T a, T b) { return a.compareTo(b) >= 0 ? a : b; }
    static <A, B extends A> A choose(boolean first, A a, B b) { return first ? a : b; }
    static <T> int count(T[] all) { return all.length; }
    static <T> void swap(T[] all, int i, int j) { T t = all[i]; all[i] = all[j]; all[j] = t; }
    static <T> String kind(T x) { return "T " + x; }
    static String kind(String x) { return "String " + x; }
    static <T> T none() { return null; }
    <T> T same(T x) { return x; }

    public static void main(String[] args) {
        int n = id(5) + id(6);
        String s = id("a") + Methods.<String>id("b");
        System.out.println(n + s + id('c') + id(null));
        System.out.println(max(3, 9) + " " + max("pear", "apple") + " " + max(2.5, 1.5) + " " + max('a', 'b'));
        Object o = first(1, "x");
        Number m = first(1, 2.0);
        Comparable<?> c = first("z", 2);
        System.out.println(o + " " + m + " " + c);
        System.out.println(choose(true, "a", "b").length() + choose(false, (Object) 1, "bc").toString());
        Integer[] all = {1, 2, 3};
        swap(all, 0, 2);
        System.out.println(count(all) + " " + all[0] + all[1] + all[2]);
        System.out.println(kind("s") + ", " + kind(1) + ", " + kind((Object) "o") + ", " + Methods.<String>kind("t"));
        String z = none();
        Integer q = Methods.none();
        System.out.println(z + q + (none() == null));
        System.out.println(new Methods(4.75).kind + ", " + new Methods("w").kind + ", " + new <Integer>Methods(8).kind);
        System.out.println(new Methods("x").same("y").length() + id(id(id("deep"))).length());
        var v = first("a", "b");
        System.out.println(v.length());
        System.out.println(id(new int[] {7})[0] + first(new String[] {"p"}, new String[0])[0]);
        long wide = id(3);
        double real = max(4, 5);
        System.out.println(wide + real);
    }
}
