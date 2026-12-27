import java.util.function.Function;
class BadParameterCount {
    public static void main(String[] args) {
        Function<String, String> f = (a, b) -> a + b;
    }
}
