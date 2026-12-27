import java.util.function.*;

/** An uncaught exception when a lambda returns null and it is used as a value. */
class NullResult {
    public static void main(String[] args) {
        Function<String, String> pick = s -> s.length() > 3 ? s : null;
        Function<String, Integer> length = s -> s.length();
        System.out.println(pick.apply("abcd").length());
        System.out.println(length.apply(pick.apply("ab")));
    }
}
