import java.util.HashMap;
import java.util.Map;

/** The value type of `put` must match the map's value type. */
class BadMapPutType {
    public static void main(String[] args) {
        Map<String, Integer> m = new HashMap<>();
        m.put("a", "b");
        System.out.println(m);
    }
}
