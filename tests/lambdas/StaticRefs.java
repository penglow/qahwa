import java.util.function.*;

/** JLS 15.13.1, 15.13.2: static method references, overloads and conversions. */
class StaticRefs {
    interface TwoStr { String f(String a, String b); }
    interface VoidInt { void f(int x); }
    interface Zero { int z(); }
    interface ArrSum { int a(int[] xs); }
    interface OneArg { int o(int x); }
    interface TwoArgs { int t(int a, int b); }
    interface ThreeArgs { String h(String a, String b, String c); }

    static int pick(int x) { return x + 1; }
    static String pick(String s) { return "s" + s; }
    static int pick(int x, int y) { return x + y; }
    static String sum(String sep, String... parts) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) sb.append(sep);
            sb.append(parts[i]);
        }
        return sb.toString();
    }
    static int sumAll(int... xs) {
        int total = 0;
        for (int x : xs) total += x;
        return total;
    }
    static int twice(int x) { return x * 2; }
    static int takeLong(long x) { return (int) x + 1; }
    static double toDouble(int x) { return x / 2.0; }
    static String make(int x) { return "v" + x; }
    static int produce(String s) { System.out.println("produce " + s); return s.length(); }
    static int zeroProduce() { System.out.println("zeroProduce"); return 7; }
    static <T> T first(T a, T b) { return a; }
    static <T> T echo(T x) { return x; }
    static <T extends Comparable<T>> T bigger(T a, T b) { return a.compareTo(b) >= 0 ? a : b; }
    static String choose1(long x) { return "long"; }
    static String choose1(int x) { return "int"; }
    static String choose2(Integer x) { return "Integer"; }
    static String choose2(int x) { return "int"; }

    public static void main(String[] args) {
        IntUnaryOperator a = StaticRefs::pick;
        Function<String, String> b = StaticRefs::pick;
        IntBinaryOperator c = StaticRefs::pick;
        System.out.println(a.applyAsInt(5) + " " + b.apply("x") + " " + c.applyAsInt(2, 3));
        ThreeArgs va = StaticRefs::sum;
        TwoArgs varTwo = StaticRefs::sumAll;
        Zero varZero = StaticRefs::sumAll;
        ArrSum fixedArr = StaticRefs::sumAll;
        OneArg varOne = StaticRefs::sumAll;
        System.out.println(va.h("-", "a", "b") + " " + varTwo.t(3, 4) + " " + varZero.z()
                + " " + fixedArr.a(new int[]{5, 6}) + " " + varOne.o(8));
        Function<Integer, Integer> box = StaticRefs::twice;
        IntFunction<Integer> boxResult = StaticRefs::twice;
        IntFunction<Object> narrower = StaticRefs::make;
        System.out.println(box.apply(4) + " " + boxResult.apply(5) + " " + narrower.apply(6));
        IntUnaryOperator widerParam = StaticRefs::takeLong;
        IntFunction<Double> widenResult = StaticRefs::toDouble;
        System.out.println(widerParam.applyAsInt(7) + " " + widenResult.apply(8));
        Consumer<String> discards = StaticRefs::produce;
        discards.accept("hi");
        Runnable noArgDiscards = StaticRefs::zeroProduce;
        noArgDiscards.run();
        TwoStr explicit = StaticRefs::<String>first;
        TwoStr explicitBigger = StaticRefs::<String>bigger;
        Function<String, String> inferredEcho = StaticRefs::echo;
        Function<Integer, Integer> boxedEcho = StaticRefs::echo;
        System.out.println(explicit.f("p", "q") + " " + explicitBigger.f("r", "s")
                + " " + inferredEcho.apply("t") + " " + boxedEcho.apply(9));
        Function<Integer, String> c1 = StaticRefs::choose1;
        Function<Integer, String> c2 = StaticRefs::choose2;
        System.out.println(c1.apply(5) + " " + c2.apply(5) + " " + choose2(5) + " " + choose2(Integer.valueOf(5)));
        VoidInt voidRef = StaticRefs::twice;
        voidRef.f(3);
        Function<String, String> strRef = StaticRefs::pick;
        System.out.println(strRef.apply("w"));
    }
}
