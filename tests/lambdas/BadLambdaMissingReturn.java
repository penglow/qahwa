import java.util.function.Function;
class BadLambdaMissingReturn {
    public static void main(String[] args) {
        Function<String, String> f = s -> { s.length(); };
    }
}
