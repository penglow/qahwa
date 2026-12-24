// Uses: lambdas, functional interfaces, method references
import java.util.*;
import java.util.function.*;
public class LambdaOps {
    interface Op { int apply(int a, int b); }
    static int fold(int[] xs, int start, Op op) {
        int acc = start;
        for (int x : xs) acc = op.apply(acc, x);
        return acc;
    }
    public static void main(String[] args) {
        int[] xs = {3, 1, 4, 1, 5, 9, 2, 6};
        System.out.println(fold(xs, 0, (a, b) -> a + b));
        System.out.println(fold(xs, 1, (a, b) -> a * b));
        System.out.println(fold(xs, Integer.MIN_VALUE, Math::max));
        Function<Integer, Integer> twice = x -> x * 2;
        Function<Integer, Integer> inc = x -> x + 1;
        System.out.println(twice.andThen(inc).apply(5) + " " + twice.compose(inc).apply(5));
        BiFunction<String, Integer, String> rep = String::repeat;
        System.out.println(rep.apply("ab", 3));
        Predicate<String> empty = String::isEmpty;
        System.out.println(empty.negate().test(""));
        Supplier<List<String>> make = ArrayList::new;
        List<String> l = make.get();
        l.add("z");
        BinaryOperator<Integer> sub = (a, b) -> a - b;
        System.out.println(l + " " + sub.apply(3, 10));
    }
}
