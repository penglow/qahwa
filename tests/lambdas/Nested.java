import java.util.*;
import java.util.function.*;

/** Lambdas returning lambdas, with local and anonymous classes around them. */
class Nested {
    interface Inner { int apply(int c); }
    interface Mid { Inner apply(int b); }
    interface Outer { Mid apply(int a); }
    interface Wrap { String wrap(String s); }
    interface Src { String get(); }

    public static void main(String[] args) {
        Outer add = a -> b -> c -> a + b + c;
        System.out.println(add.apply(1).apply(2).apply(3));
        Function<Integer, Function<Integer, Function<Integer, Integer>>> boxed = a -> b -> c -> a * b + c;
        System.out.println(boxed.apply(2).apply(3).apply(4));
        List<String> order = new ArrayList<>();
        Outer logged = a -> {
            order.add("a" + a);
            return b -> {
                order.add("b" + b);
                return c -> {
                    order.add("c" + c);
                    return a + b + c;
                };
            };
        };
        Mid mid = logged.apply(1);
        order.add("mid");
        Inner in = mid.apply(2);
        order.add("inner");
        System.out.println(in.apply(3) + " " + order);
        Wrap local = s -> {
            int n = s.length();
            class Local {
                String tag() { return "<" + s + n + ">"; }
            }
            return new Local().tag();
        };
        System.out.println(local.wrap("ab"));
        Wrap anon = s -> new Object() {
            @Override public String toString() { return "{" + s.toUpperCase() + "}"; }
        }.toString();
        System.out.println(anon.wrap("cd"));
        Src triple = () -> new Object() {
            String run() {
                Wrap w = s -> s + "!";
                return w.wrap("deep");
            }
            @Override public String toString() { return run(); }
        }.toString();
        System.out.println(triple.get());
        IntUnaryOperator f = x -> x + 1;
        IntUnaryOperator g = x -> x * 2;
        IntBinaryOperator h = (x, y) -> x - y;
        System.out.println(f.applyAsInt(5) + " " + g.applyAsInt(5) + " " + h.applyAsInt(9, 4));
        int outer = 10;
        IntFunction<IntUnaryOperator> maker = k -> {
            class Add {
                final int base = k + outer;
                int run(int v) { return v + base; }
            }
            return v -> new Add().run(v);
        };
        System.out.println(maker.apply(3).applyAsInt(4));
        IntFunction<IntUnaryOperator> anonMaker = k -> new IntUnaryOperator() {
            public int applyAsInt(int v) { return v * k; }
        };
        System.out.println(anonMaker.apply(6).applyAsInt(7));
        IntSupplier complex = () -> new Object() {
            int calc() {
                Supplier<Integer> s = () -> 21;
                return s.get() * 2;
            }
            @Override public String toString() { return "" + calc(); }
        }.toString().length();
        System.out.println(complex.getAsInt());
        Supplier<Supplier<Supplier<String>>> chains = () -> () -> () -> "bottom";
        System.out.println(chains.get().get().get());
        Wrap comma = s -> {
            Wrap inner = t -> t + "," + s;
            return inner.wrap(s);
        };
        System.out.println(comma.wrap("x"));
    }
}
