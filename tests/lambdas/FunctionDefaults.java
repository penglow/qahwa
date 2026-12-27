import java.util.*;
import java.util.function.*;

/** Default and static helpers of java.util.function, with call order and null checks. */
class FunctionDefaults {
    static void npe(String label, Runnable action) {
        try {
            action.run();
            System.out.println(label + " no");
        } catch (NullPointerException e) {
            System.out.println(label + " npe");
        }
    }

    public static void main(String[] args) {
        Function<String, String> trim = s -> { System.out.print("t(" + s + ") "); return s.trim(); };
        Function<String, String> up = s -> { System.out.print("u(" + s + ") "); return s.toUpperCase(); };
        System.out.println("-> " + trim.andThen(up).apply(" a "));
        System.out.println("-> " + trim.compose(up).apply(" a "));
        Function<String, String> id = Function.identity();
        String obj = new String("same");
        System.out.println("identity " + id.apply("x") + " " + (id.apply(obj) == obj));
        Predicate<Integer> pos = x -> { System.out.print("pos" + x + " "); return x > 0; };
        Predicate<Integer> even = x -> { System.out.print("even" + x + " "); return x % 2 == 0; };
        System.out.println(pos.negate().test(1) + " " + pos.negate().test(-1));
        System.out.println(pos.and(even).test(-2));
        System.out.println(pos.and(even).test(2));
        System.out.println(pos.or(even).test(1));
        System.out.println(pos.or(even).test(-2));
        System.out.println(Predicate.not(pos).test(-3));
        Predicate<String> isA = Predicate.isEqual("a");
        Predicate<String> isNull = Predicate.isEqual(null);
        System.out.println(isA.test("a") + " " + isA.test("b") + " " + isA.test(null)
                + " " + isNull.test(null) + " " + isNull.test("a"));
        BinaryOperator<String> min = BinaryOperator.minBy(Comparator.naturalOrder());
        BinaryOperator<String> max = BinaryOperator.maxBy(Comparator.naturalOrder());
        BinaryOperator<String> minLen = BinaryOperator.minBy(Comparator.comparingInt(String::length));
        System.out.println(min.apply("b", "a") + " " + min.apply("a", "a")
                + " " + max.apply("b", "a") + " " + max.apply("a", "a") + " " + minLen.apply("ccc", "dd"));
        UnaryOperator<String> uid = UnaryOperator.identity();
        UnaryOperator<String> ex = s -> { System.out.print("e(" + s + ") "); return s + "!"; };
        String same = new String("s");
        System.out.println((uid.apply(same) == same) + " " + ex.andThen(uid).apply("x"));
        System.out.println(ex.compose(uid).apply("y"));
        BiFunction<Integer, Integer, Integer> add = (a, b) -> { System.out.print("add "); return a + b; };
        Function<Integer, Integer> dbl = x -> { System.out.print("dbl "); return x * 2; };
        System.out.println(add.andThen(dbl).apply(3, 4));
        Consumer<String> c1 = s -> System.out.print("c1(" + s + ") ");
        Consumer<String> c2 = s -> System.out.print("c2(" + s + ") ");
        c1.andThen(c2).accept("x");
        System.out.println();
        BiConsumer<String, Integer> b1 = (s, n) -> System.out.print("b1(" + s + n + ") ");
        BiConsumer<String, Integer> b2 = (s, n) -> System.out.print("b2(" + s + n + ") ");
        b1.andThen(b2).accept("q", 1);
        System.out.println();
        IntUnaryOperator inc = x -> { System.out.print("inc "); return x + 1; };
        IntUnaryOperator two = x -> { System.out.print("two "); return x * 2; };
        System.out.println(inc.compose(two).applyAsInt(3));
        System.out.println(inc.andThen(two).applyAsInt(3));
        System.out.println(IntUnaryOperator.identity().applyAsInt(9));
        LongUnaryOperator linc = x -> { System.out.print("linc "); return x + 1; };
        LongUnaryOperator ltwo = x -> { System.out.print("ltwo "); return x * 2; };
        System.out.println(linc.compose(ltwo).applyAsLong(3));
        System.out.println(linc.andThen(ltwo).applyAsLong(3));
        DoubleUnaryOperator dinc = x -> { System.out.print("dinc "); return x + 1; };
        DoubleUnaryOperator dtwo = x -> { System.out.print("dtwo "); return x * 2; };
        System.out.println(dinc.compose(dtwo).applyAsDouble(3));
        System.out.println(dinc.andThen(dtwo).applyAsDouble(3));
        IntPredicate ip = x -> { System.out.print("ip" + x + " "); return x > 0; };
        System.out.println(ip.negate().test(1) + " " + ip.and(x -> x < 10).test(5) + " " + ip.or(x -> x == -1).test(-1));
        BiPredicate<String, Integer> bp = (s, n) -> { System.out.print("bp "); return s.length() == n; };
        BiPredicate<String, Integer> bq = (s, n) -> { System.out.print("bq "); return n > 0; };
        System.out.println(bp.and(bq).test("a", 1) + " " + bp.or(bq).test("a", -1) + " " + bp.negate().test("a", 1));
        IntConsumer ic = x -> System.out.print("ic" + x + " ");
        IntConsumer ic2 = x -> System.out.print("ic2" + x + " ");
        ic.andThen(ic2).accept(4);
        System.out.println();
        npe("andThen null", () -> trim.andThen(null));
        npe("compose null", () -> trim.compose(null));
        npe("pred and null", () -> pos.and(null));
        npe("pred or null", () -> pos.or(null));
        npe("pred not null", () -> Predicate.not(null));
        npe("consumer andThen null", () -> c1.andThen(null));
        npe("bi andThen null", () -> add.andThen(null));
        npe("biConsumer andThen null", () -> b1.andThen(null));
        npe("iuo compose null", () -> inc.compose(null));
        npe("iuo andThen null", () -> inc.andThen(null));
        npe("luo andThen null", () -> linc.andThen(null));
        npe("duo compose null", () -> dinc.compose(null));
        npe("minBy null", () -> BinaryOperator.minBy(null));
        npe("maxBy null", () -> BinaryOperator.maxBy(null));
        npe("null receiver", () -> {
            Function<String, String> none = null;
            none.andThen(trim);
        });
        npe("null receiver call", () -> {
            Consumer<String> none = null;
            none.andThen(c1);
        });
    }
}
