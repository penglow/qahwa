import java.util.function.Function;
class BadRefStaticness {
    static String stat(String s) { return s; }
    public static void main(String[] args) {
        BadRefStaticness obj = new BadRefStaticness();
        Function<String, String> f = obj::stat;
    }
}
