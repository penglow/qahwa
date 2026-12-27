import java.util.function.*;

/** JLS 15.12.2.1, 15.12.2.5: overloads chosen for lambdas and method references. */
class Overloads {
    static String arity(Runnable r) { r.run(); return "run"; }
    static String arity(Supplier<String> s) { return "sup:" + s.get(); }
    static String arity(Function<String, String> f) { return "fun:" + f.apply("a"); }
    static String arity(BiFunction<String, String, String> f) { return "bi:" + f.apply("a", "b"); }

    static String use(Consumer<String> c) { c.accept("hi"); return "cons"; }
    static String use(Function<String, String> f) { return "fun " + f.apply("hi"); }
    static String use(IntUnaryOperator f) { return "int " + f.applyAsInt(4); }
    static String use(IntPredicate p) { return "pred " + p.test(4); }

    static String pickVoid(Consumer<String> c) { c.accept("v"); return "consumer"; }
    static String pickVoid(Function<String, Integer> f) { return "function " + f.apply("vv"); }

    static int prim(Function<String, Integer> f) { return f.apply("ab") + 100; }
    static String prim(ToIntFunction<String> f) { return "toInt" + f.applyAsInt("ab"); }

    static String prim2(ToIntFunction<String> f) { return "toInt" + f.applyAsInt("ab"); }
    static long prim2(Function<String, Long> f) { return f.apply("ab") + 100L; }

    static String primRef(IntUnaryOperator f) { return "iuo " + f.applyAsInt(5); }
    static String primRef(Function<Integer, Integer> f) { return "fun " + f.apply(5); }

    static String kind() { return "zero"; }
    static String kind(Object x) { return "Object"; }
    static String kind(String x) { return "String"; }
    static String kind(int x) { return "int"; }
    static String kind(long x) { return "long"; }

    static String num(int x) { return "int"; }
    static String num(long x) { return "long"; }

    static String gen(String s) { return "plain:" + s; }
    static <T extends CharSequence> String gen(T t) { return "generic:" + t; }
    static String obj(String s) { return "plainObj:" + s; }
    static <T> String obj(T t) { return "genericObj:" + t; }

    public static void main(String[] args) {
        System.out.println(arity(() -> System.out.println("side")));
        System.out.println(arity(() -> "v"));
        System.out.println(arity(s -> s + "!"));
        System.out.println(arity((a, b) -> a + b));
        System.out.println(use((String s) -> System.out.println(s)));
        System.out.println(use((String s) -> s + "!"));
        System.out.println(use((String s) -> { return s.toUpperCase(); }));
        System.out.println(use((String s) -> { System.out.println(s); }));
        System.out.println(use((int x) -> x + 1));
        System.out.println(use((int x) -> x * 2));
        System.out.println(use((int x) -> x > 0));
        System.out.println(pickVoid((String s) -> { s.length(); }));
        System.out.println(pickVoid((String s) -> { return s.length(); }));
        System.out.println(prim((String s) -> s.length()));
        System.out.println(prim2((String s) -> s.length()));
        System.out.println(prim2((String s) -> (long) s.length()));
        System.out.println(primRef((int x) -> x + 1));
        System.out.println(primRef((Integer x) -> x + 1));
        Supplier<String> k0 = Overloads::kind;
        Function<String, String> k1 = Overloads::kind;
        Function<Object, String> k2 = Overloads::kind;
        Function<Integer, String> k3 = Overloads::kind;
        IntFunction<String> k4 = Overloads::kind;
        Function<Short, String> k5 = Overloads::kind;
        Function<Long, String> k6 = Overloads::kind;
        System.out.println(k0.get() + " " + k1.apply("s") + " " + k2.apply(new Object()) + " " + k3.apply(5)
                + " " + k4.apply(5) + " " + k5.apply((short) 5) + " " + k6.apply(5L));
        System.out.println(kind(5) + " " + kind(5L) + " " + kind((short) 5) + " " + kind("s")
                + " " + kind((Object) "s") + " " + kind(5.0));
        IntFunction<String> n1 = Overloads::num;
        LongFunction<String> n2 = Overloads::num;
        Function<Integer, String> n3 = Overloads::num;
        Function<Short, String> n4 = Overloads::num;
        Function<Long, String> n5 = Overloads::num;
        Function<Byte, String> n6 = Overloads::num;
        Function<Character, String> n7 = Overloads::num;
        System.out.println(n1.apply(1) + " " + n2.apply(1L) + " " + n3.apply(1) + " " + n4.apply((short) 1)
                + " " + n5.apply(1L) + " " + n6.apply((byte) 1) + " " + n7.apply('a') + " " + num((short) 1));
        Function<String, String> g1 = Overloads::gen;
        Function<CharSequence, String> g2 = Overloads::gen;
        Function<Integer, String> o1 = Overloads::obj;
        Function<String, String> o2 = Overloads::obj;
        System.out.println(g1.apply("x") + " " + g2.apply("y") + " " + gen("z") + " " + gen((CharSequence) "w"));
        System.out.println(o1.apply(5) + " " + o2.apply("q") + " " + obj("r") + " " + obj(5));
    }
}
