/** A wrong value goes on unnoticed until something needs its type. */
class WrongValueUsed {
    static class Box<T> { T v; T get() { return v; } }
    @SuppressWarnings({"unchecked", "rawtypes"})
    static <T> Box<T> bad(Object o) { Box b = new Box(); b.v = o; return b; }
    static void any(Object o) { System.out.println("any " + o); }
    static <T> T id(T t) { System.out.println("id " + t); return t; }
    static int noisy() { System.out.println("noisy"); return 1; }
    static void two(String s, int i) { System.out.println("two"); }
    public static void main(String[] args) {
        Box<String> s = bad(1);
        Object o = s.get();
        s.get();
        System.out.println(o + " " + (s.get() == null) + " " + (s.v != "x") + " " + (o instanceof String));
        Box<Integer> i = bad("text");
        System.out.println("i" + i.get());
        Object k = args.length == 0 ? s.get() : null;
        System.out.println(k);
        two(s.get(), noisy());
    }
}
