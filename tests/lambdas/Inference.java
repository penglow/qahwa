import java.util.*;
import java.util.function.*;

/** JLS 18: type arguments inferred from lambdas, wildcards and generic helpers. */
class Inference {
    static <A, B> List<B> map(List<A> xs, Function<? super A, ? extends B> f) {
        List<B> out = new ArrayList<>();
        for (A a : xs) out.add(f.apply(a));
        return out;
    }
    static <A> A fold(List<A> xs, A init, BinaryOperator<A> op) {
        A acc = init;
        for (A x : xs) acc = op.apply(acc, x);
        return acc;
    }
    static <A, B, C> Function<A, C> compose(Function<? super B, ? extends C> g, Function<? super A, ? extends B> f) {
        return a -> g.apply(f.apply(a));
    }
    static <A, B, C> C then(A x, Function<? super A, ? extends B> f, Function<? super B, ? extends C> g) {
        return g.apply(f.apply(x));
    }
    static <A, B> Function<A, B> curry2(BiFunction<A, A, B> f, A a) {
        return b -> f.apply(a, b);
    }
    static <T, R> R applyTo(T x, Function<? super T, ? extends R> f) { return f.apply(x); }
    static <R> R compute(Function<String, R> f) { return f.apply("abc"); }
    static class Box<T> {
        final T v;
        Box(T v) { this.v = v; }
        <R> Box<R> map(Function<? super T, ? extends R> f) { return new Box<>(f.apply(v)); }
        <R> R fold(R init, BiFunction<R, ? super T, R> f) { return f.apply(init, v); }
    }
    static <T extends Comparable<? super T>> Comparator<T> natural() {
        return (a, b) -> a.compareTo(b);
    }
    static <T, U extends Comparable<? super U>> Comparator<T> by(Function<? super T, ? extends U> key) {
        return (a, b) -> key.apply(a).compareTo(key.apply(b));
    }
    static <T> List<T> sorted(List<T> xs, Comparator<? super T> cmp) {
        List<T> copy = new ArrayList<>(xs);
        copy.sort(cmp);
        return copy;
    }

    public static void main(String[] args) {
        List<String> words = List.of("a", "bb", "ccc");
        List<Integer> lens = map(words, s -> s.length());
        List<Number> nums = map(words, s -> s.length());
        List<String> texts = map(map(words, s -> s.length()), n -> "n" + n);
        System.out.println(lens + " " + nums + " " + texts);
        System.out.println(fold(List.of(1, 2, 3), 0, (a, b) -> a + b));
        System.out.println(fold(List.of("a", "b", "c"), "", (a, b) -> a + b));
        Function<String, Integer> f = compose(String::length, String::trim);
        System.out.println(f.apply("  zz "));
        Function<String, Integer> g = compose(s -> s.length(), s -> s + "!");
        System.out.println(g.apply("xy"));
        int tw = then("abc", s -> s.length(), n -> n * 2);
        System.out.println(tw);
        Integer ap = applyTo("abc", s -> s.length());
        Number num = applyTo("abcd", String::length);
        System.out.println(ap + " " + num);
        Function<Integer, Integer> add5 = curry2((a, b) -> a + b, 5);
        System.out.println(add5.apply(7));
        int count = compute(s -> s.length());
        String upper = compute(s -> s.toUpperCase() + "!");
        System.out.println(count + " " + upper);
        Function<String, Integer> f1 = s -> s.length();
        Function<String, String> f2 = s -> s.toUpperCase();
        System.out.println(f1.apply("hey") + " " + f2.apply("hey"));
        Box<String> b = new Box<>("hello");
        Box<Integer> bl = b.map(String::length);
        Box<String> bs = bl.map(n -> "v" + n);
        System.out.println(bs.v + " " + b.fold(1, (acc, s) -> acc + s.length()));
        List<String> list = new ArrayList<>(List.of("bbb", "a", "cc", "dd"));
        list.sort(by(String::length));
        System.out.println(list);
        System.out.println(by(String::length).compare("xx", "yyy"));
        list.sort(by(String::length).thenComparing(Comparator.naturalOrder()));
        System.out.println(list);
        System.out.println(sorted(words, natural()).get(0));
        Integer explicit = Inference.<String, Integer>applyTo("xy", s -> s.length());
        System.out.println(explicit);
        Predicate<? super Integer> pos = (Number n) -> n.intValue() > 0;
        Predicate<? super Integer> implicit = x -> x > 0;
        Consumer<? super String> seq = (CharSequence s) -> System.out.println("seq " + s.length());
        Function<? super String, ? extends CharSequence> wildRef = String::trim;
        System.out.println(pos.test(5) + " " + pos.test(-1) + " " + implicit.test(2) + " "
                + implicit.test(-2) + " [" + wildRef.apply("  q ") + "]");
        seq.accept("abc");
        Object o = (Runnable & java.io.Serializable) () -> System.out.println("run");
        ((Runnable) o).run();
        System.out.println(o instanceof java.io.Serializable);
        Function<String, String> ser = (Function<String, String> & java.io.Serializable) s -> s + "!";
        System.out.println(ser.apply("q"));
        IntUnaryOperator both = (IntUnaryOperator & java.io.Serializable) v -> v + 1;
        System.out.println(both.applyAsInt(4));
    }
}
