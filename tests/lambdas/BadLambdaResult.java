import java.util.function.IntUnaryOperator;
class BadLambdaResult {
    public static void main(String[] args) {
        IntUnaryOperator f = x -> "text";
    }
}
