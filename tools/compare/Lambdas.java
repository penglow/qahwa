import java.util.ArrayList;
import java.util.List;
import java.util.function.*;

/** Mistakes inside lambdas and method references, and in what `javac` and the JVM add around them. The argument is the
 * number of the case. */
class Lambdas {
    int f;
    String t;
    Lambdas other;
    static int zero;
    static int[] none;
    static String nothing() { return null; }
    static Integer noBox() { return null; }
    static int half(int i) { return i / zero; }
    static int sum(int... all) { return all[5]; }
    static Integer noSum(Integer... all) { return null; }
    int own(int i) { return t.length() + i; }
    Integer missing() { return null; }
    Lambdas() { }
    Lambdas(int i) { f = 1 / i; }
    Lambdas(String s) { f = s.length(); }
    Supplier<Integer> field = () -> t.length();
    static final Supplier<Integer> CONSTANT = () -> none.length;
    static final IntUnaryOperator NAMED = Lambdas::half;
    static final Function<Integer, Integer> SPREAD = Lambdas::sum;
    class Inner {
        int k = 0;
        Supplier<Integer> deep() { return () -> other.f + k; }
        Supplier<Integer> deeper() { return () -> ((Supplier<Integer>) () -> t.length() / k).get(); }
    }
    interface Shape { double area(); default Supplier<Double> later() { return () -> area() / nothing().length(); } }
    interface Two<A, B> { B go(A a, A b); }
    interface IntTwo extends Two<Integer, Integer> { Integer go(Integer a, Integer b); }
    static <T> void each(List<T> list, Consumer<? super T> c) { for (T t : list) c.accept(t); }
    @SuppressWarnings({"unchecked", "rawtypes"})
    static void raw(Function f, Object o) { f.apply(o); }

    static void go(int n) {
        Lambdas a = new Lambdas(), no = null;
        int[] numbers = {1, 2};
        String s = nothing();
        Integer box = noBox();
        switch (n) {
            case 0 -> ((Runnable) () -> { throw new IllegalStateException("thrown"); }).run();
            case 1 -> ((Runnable) () -> s.length()).run();
            case 2 -> ((IntSupplier) () -> box).getAsInt();
            case 3 -> ((IntUnaryOperator) i -> numbers[i]).applyAsInt(2);
            case 4 -> ((IntBinaryOperator) (x, y) -> x / y).applyAsInt(1, 0);
            case 5 -> ((Supplier<Integer>) no::missing).get();
            case 6 -> ((Supplier<Integer>) a.other::missing).get();
            case 7 -> ((IntSupplier) a::missing).getAsInt();
            case 8 -> ((Function<Lambdas, Integer>) Lambdas::missing).apply(null);
            case 9 -> ((ToIntFunction<Lambdas>) Lambdas::missing).applyAsInt(a);
            case 10 -> ((IntUnaryOperator) a::own).applyAsInt(1);
            case 11 -> NAMED.applyAsInt(1);
            case 12 -> SPREAD.apply(1);
            case 13 -> SPREAD.apply(null);
            case 14 -> CONSTANT.get();
            case 15 -> a.field.get();
            case 16 -> a.new Inner().deep().get();
            case 17 -> a.new Inner().deeper().get();
            case 18 -> { Lambdas b = new Lambdas(); b.t = ""; b.new Inner().deeper().get(); }
            case 19 -> ((Shape) () -> 2).later().get();
            case 20 -> ((IntFunction<Lambdas>) Lambdas::new).apply(0);
            case 21 -> ((Function<String, Lambdas>) Lambdas::new).apply(null);
            case 22 -> ((Function<Integer, Lambdas>) Lambdas::new).apply(null);
            case 23 -> ((IntFunction<int[]>) int[]::new).apply(-3);
            case 24 -> ((Function<Integer, int[]>) int[]::new).apply(null);
            case 25 -> raw((Function<String, Integer>) x -> x.length(), 5);
            case 26 -> raw((Function<String, Integer>) String::length, 5);
            case 27 -> raw((Function<Integer[], Integer>) Lambdas::noSum, "a");
            case 28 -> ((ToIntFunction<Integer>) Lambdas::noSum).applyAsInt(5);
            case 29 -> each(List.of(3, 2, 1, 0), i -> half(6 / i));
            case 30 -> each(new ArrayList<>(List.of("a", "bc")), x -> x.charAt(1));
            case 31 -> ((IntTwo) (x, y) -> x + y).go(1, null);
            case 32 -> { Two<Integer, Integer> two = (IntTwo) (x, y) -> x / y; two.go(1, 0); }
            case 33 -> ((Function<Integer, Function<Integer, Integer>>) x -> y -> x / y).apply(1).apply(0);
            case 34 -> ((Runnable) () -> ((Runnable) () -> ((Runnable) () -> half(1)).run()).run()).run();
            case 35 -> ((Function<Integer, Integer>) x -> x + 1).andThen(x -> x / zero).apply(1);
            case 36 -> ((Function<Integer, Integer>) x -> x / zero).compose((Integer x) -> x + 1).apply(1);
            case 37 -> ((Function<Integer, Integer>) x -> x + 1).andThen(null);
            case 38 -> ((Predicate<String>) x -> x.isEmpty()).negate().and(x -> true).test(null);
            case 39 -> ((Supplier<Runnable>) () -> null).get().run();
            case 40 -> {
                class Local { int g = half(1); }
                ((Supplier<Local>) Local::new).get();
            }
            case 41 -> {
                Object o = new Object() { public String toString() { return ((Supplier<String>) () -> "" + s.length()).get(); } };
                o.toString();
            }
            case 42 -> {
                try {
                    ((Runnable) () -> half(1)).run();
                } catch (ArithmeticException e) {
                    throw new IllegalArgumentException("again", e);
                }
            }
            case 43 -> { Runnable r = null; r.run(); }
            case 44 -> ((Consumer<Object>) System.out::println).andThen(x -> { throw new RuntimeException("" + x); }).accept(4);
            case 45 -> ((Supplier<Object>) () -> (Integer) (Object) "text").get();
            case 46 -> { Runnable r = (Runnable) (Object) (Supplier<Object>) () -> 1; }
        }
    }

    public static void main(String[] args) {
        go(Integer.parseInt(args[0]));
    }
}
