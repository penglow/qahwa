import java.util.function.Function;
class BadRefNotFound {
    public static void main(String[] args) {
        Function<String, Integer> f = String::noSuchMethod;
    }
}
