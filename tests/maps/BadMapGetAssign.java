import java.util.HashMap;
import java.util.Map;

/** The result of `get` has the map's value type, not another type. */
class BadMapGetAssign {
    public static void main(String[] args) {
        Map<String, Integer> m = new HashMap<>();
        m.put("a", 1);
        String s = m.get("a");
        System.out.println(s);
    }
}
