import java.util.function.*;

/** JLS 15.12.2.5, 9.9: the more specific functional interface type wins. */
class FunctionalSubtypes {
    interface Sink<T> { void put(T t); }
    interface StringSink extends Sink<String> { }
    interface SubSupplier extends Supplier<String> { }
    interface StrFunc extends Function<String, String> { }
    static String pick(Sink<String> s) { s.put("pick"); return "sink"; }
    static String pick(StringSink s) { s.put("pick"); return "stringSink"; }
    static String supply(Supplier<String> s) { return "supplier " + s.get(); }
    static String supply(SubSupplier s) { return "sub " + s.get(); }
    static String use(Function<String, String> f) { return "function " + f.apply("x"); }
    static String use(UnaryOperator<String> f) { return "unary " + f.apply("x"); }
    static String str(StrFunc f) { return "strfunc " + f.apply("x"); }
    static String str(Function<String, String> f) { return "function " + f.apply("x"); }
    interface Num { int get(); }
    interface SmallNum extends Num { int get(); }
    static String num(Num n) { return "num " + n.get(); }
    static String num(SmallNum n) { return "small " + n.get(); }
    public static void main(String[] args) {
        System.out.println(pick(s -> System.out.println("put " + s)));
        System.out.println(pick((StringSink) s -> System.out.println("cast " + s)));
        System.out.println(pick(System.out::println));
        System.out.println(supply(() -> "one"));
        System.out.println(supply((SubSupplier) () -> "two"));
        System.out.println(use(s -> s + "!"));
        System.out.println(use((String s) -> s + "?"));
        System.out.println(str(s -> s + "#"));
        System.out.println(str((Function<String, String>) s -> s + "$"));
        System.out.println(num(() -> 5));
        System.out.println(num((SmallNum) () -> 6));
        Supplier<String> plain = () -> "p";
        SubSupplier sub = () -> "s";
        System.out.println(supply(plain) + " / " + supply(sub));
    }
}
