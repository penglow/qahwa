import java.util.function.Consumer;
import java.util.function.Function;
class BadAmbiguousLambda {
    static String pick(Consumer<String> c) { c.accept("x"); return "c"; }
    static String pick(Function<String, Integer> f) { return "f" + f.apply("x"); }
    public static void main(String[] args) {
        System.out.println(pick(s -> s.length()));
    }
}
