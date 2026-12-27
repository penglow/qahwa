import java.util.function.BiFunction;
class BadRefAmbiguous {
    static String join(String a, Object b) { return "so"; }
    static String join(Object a, String b) { return "os"; }
    public static void main(String[] args) {
        BiFunction<String, String, String> f = BadRefAmbiguous::join;
    }
}
