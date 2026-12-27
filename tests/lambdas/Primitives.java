import java.util.function.*;

/** JLS 5.3, 15.27.3: lambda bodies with primitive and reference conversions. */
class Primitives {
    interface MakeInt { int make(); }
    interface MakeLong { long make(); }
    interface MakeDouble { double make(); }
    interface MakeObject { Object make(); }
    interface IntToLong { long f(int x); }
    interface LongToInt { int f(long x); }
    interface CharIn { int f(char c); }
    interface CharOut { char f(int x); }
    interface BoolOut { boolean f(); }

    public static void main(String[] args) {
        MakeInt mi = () -> 5;
        MakeLong ml = () -> 5;
        MakeDouble md = () -> 5;
        MakeObject mo = () -> 5;
        MakeObject mo2 = () -> 2.5;
        System.out.println(mi.make() + " " + ml.make() + " " + md.make() + " " + mo.make() + " " + mo2.make());
        Supplier<Long> sl = () -> 5L;
        Supplier<Double> sd = () -> (double) 5;
        Supplier<Integer> si = () -> (int) 'a';
        Supplier<Character> sc = () -> 'a';
        Supplier<Number> sn = () -> 5;
        System.out.println(sl.get() + " " + sd.get() + " " + si.get() + " " + sc.get() + " " + sn.get());
        IntToLong il = x -> x;
        LongToInt li = x -> (int) x;
        CharIn ci = c -> c;
        CharOut co = x -> (char) ('A' + x);
        BoolOut bo = () -> 3 > 2;
        System.out.println(il.f(7) + " " + li.f(9L) + " " + ci.f('a') + " " + co.f(2) + " " + bo.f());
        IntUnaryOperator iu = x -> x + 1;
        IntBinaryOperator ib = (a, b) -> a * b;
        ToIntFunction<String> len = String::length;
        ToIntFunction<Integer> unbox = x -> x;
        IntFunction<String> rep = n -> "n" + n;
        IntPredicate even = x -> x % 2 == 0;
        IntSupplier is = () -> 42;
        IntConsumer ic = x -> System.out.println("int " + x);
        System.out.println(iu.applyAsInt(1) + " " + ib.applyAsInt(3, 4) + " " + len.applyAsInt("abc")
                + " " + unbox.applyAsInt(8) + " " + rep.apply(9) + " " + even.test(4) + " " + is.getAsInt());
        ic.accept(11);
        Function<Integer, Integer> boxed = x -> x + 10;
        Function<Integer, Integer> boxed2 = x -> x;
        Function<int[], Integer> arr = a -> a.length;
        Function<String, Integer> flen = s -> s.length();
        BiFunction<Integer, Integer, Integer> add = (a, b) -> a + b;
        Predicate<Integer> pos = x -> x > 0;
        Consumer<Integer> pr = x -> System.out.println("boxed " + x);
        Supplier<Integer> sup = () -> 3;
        System.out.println(boxed.apply(5) + " " + boxed2.apply(7) + " " + arr.apply(new int[3])
                + " " + flen.apply("four") + " " + add.apply(2, 3) + " " + pos.test(4) + " " + pos.test(-1) + " " + sup.get());
        pr.accept(6);
        Supplier<Integer> nullBox = () -> null;
        try {
            int x = nullBox.get();
            System.out.println("not reached " + x);
        } catch (NullPointerException e) {
            System.out.println("npe on unbox");
        }
        Function<String, Integer> nullFromString = s -> null;
        try {
            int n = nullFromString.apply("a");
            System.out.println("unexpected " + n);
        } catch (NullPointerException e) {
            System.out.println("npe at call");
        }
        DoubleToIntFunction dti = d -> (int) d;
        ToDoubleFunction<String> td = s -> s.length();
        DoubleFunction<String> df = d -> "d" + d;
        DoubleUnaryOperator duo = d -> d / 2;
        DoubleBinaryOperator dbo = (a, b) -> a - b;
        System.out.println(dti.applyAsInt(3.9) + " " + td.applyAsDouble("abcd") + " " + df.apply(1.5)
                + " " + duo.applyAsDouble(5.0) + " " + dbo.applyAsDouble(5.0, 2.0));
        LongFunction<String> lf = l -> "l" + l;
        ToLongFunction<Integer> tl = x -> x * 2L;
        LongUnaryOperator lu = x -> x + 1;
        System.out.println(lf.apply(4L) + " " + tl.applyAsLong(6) + " " + lu.applyAsLong(8L));
        Function<Long, Integer> narrow = x -> x.intValue();
        Function<Integer, Long> widen = x -> (long) x;
        Function<Integer, Long> widen2 = x -> x.longValue();
        System.out.println(narrow.apply(100L) + " " + widen.apply(5) + " " + widen2.apply(6));
        int captured = 7;
        IntFunction<Integer> capBox = x -> x + captured;
        LongSupplier capLong = () -> captured;
        DoubleSupplier capDouble = () -> captured;
        System.out.println(capBox.apply(1) + " " + capLong.getAsLong() + " " + capDouble.getAsDouble());
    }
}
