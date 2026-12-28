import java.util.function.*;
class TypedAfterUntyped {
    public static void main(String[] args) {
        Function<String, String> f = x -> x + "!";
        int v = ((IntUnaryOperator) y -> y + 1).andThen((int z) -> z * 2).applyAsInt(3);
        System.out.println(f.apply("a") + v);
    }
}
