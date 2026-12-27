import java.util.Map;

/** A primitive type cannot be a type argument. */
class BadMapKeyType {
    public static void main(String[] args) {
        Map<int, String> m = null;
        System.out.println(m);
    }
}
