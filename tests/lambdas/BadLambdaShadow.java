import java.util.function.IntUnaryOperator;
class BadLambdaShadow {
    public static void main(String[] args) {
        int x = 1;
        IntUnaryOperator f = x -> x + 1;
    }
}
