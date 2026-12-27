import java.util.function.Function;

/** JLS 9.8, 9.9: own functional interfaces, defaults, statics and Object methods. */
class OwnInterfaces {
    @FunctionalInterface interface Simple { int run(int x); }
    @FunctionalInterface interface Generic<A, B> { B apply(A a); }
    @FunctionalInterface interface WithDefaults {
        String id();
        default String twice() { return id() + id(); }
        static <T> T pick(T a, T b) { return a; }
        default String overrideMe() { return "default"; }
    }
    @FunctionalInterface interface Base { String name(); default String loud() { return name() + "!"; } }
    @FunctionalInterface interface Sub extends Base { @Override default String loud() { return name() + "!!"; } }
    interface First { int take(String s); }
    interface Second { int take(String s); }
    @FunctionalInterface interface SameTwice extends First, Second { static String kind() { return "both"; } }
    @FunctionalInterface interface ObjectMethods {
        boolean equals(Object o);
        int hashCode();
        String toString();
        int value();
    }
    interface WithOneAbstractAndStatic { void go(); static String help() { return "help"; } }
    @FunctionalInterface interface Boxed<T> {
        T get();
        default <R> Boxed<R> map(Function<? super T, ? extends R> f) { return () -> f.apply(get()); }
        default Boxed<T> twice() { return () -> get(); }
    }
    @FunctionalInterface interface Combiner<A, B, R> {
        R combine(A a, B b);
        default <C> Combiner<A, B, C> then(Function<? super R, ? extends C> f) {
            return (a, b) -> f.apply(combine(a, b));
        }
    }

    public static void main(String[] args) {
        Simple s = x -> x * 2;
        Generic<String, Integer> g = String::length;
        Generic<Integer, String> rev = n -> "n" + n;
        System.out.println(s.run(6) + " " + g.apply("abcd") + " " + rev.apply(7));
        WithDefaults w = () -> "ab";
        System.out.println(w.twice() + " " + w.overrideMe() + " " + WithDefaults.pick("x", "y"));
        Sub sub = () -> "s";
        Base asBase = sub;
        System.out.println(sub.loud() + " " + asBase.loud() + " " + asBase.name());
        SameTwice both = str -> str.length() + 1;
        First first = both;
        Second second = both;
        System.out.println(both.take("abc") + " " + first.take("de") + " " + second.take("f") + " " + SameTwice.kind());
        ObjectMethods om = () -> 9;
        System.out.println(om.value() + " " + om.equals(om) + " " + om.equals("x")
                + " " + (om.hashCode() == System.identityHashCode(om))
                + " " + (om.toString() == om.toString()));
        WithOneAbstractAndStatic ok = () -> System.out.println("go");
        ok.go();
        System.out.println(WithOneAbstractAndStatic.help());
        Boxed<String> b = () -> "abc";
        Boxed<Integer> bi = b.map(String::length);
        Boxed<String> bs = bi.map(n -> "v" + n);
        System.out.println(bs.get() + " " + b.map(String::toUpperCase).get() + " " + b.twice().get());
        Combiner<Integer, Integer, Integer> add = (x, y) -> x + y;
        Combiner<Integer, Integer, String> text = add.then(n -> "<" + n + ">");
        System.out.println(text.combine(3, 4) + " " + add.combine(5, 6));
    }
}
