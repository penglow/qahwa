import java.util.HashMap;
import java.util.Map;

/** A map is not iterable; its entry set is. */
class BadEntryFor {
    public static void main(String[] args) {
        Map<String, Integer> m = new HashMap<>();
        m.put("a", 1);
        for (Map.Entry<String, Integer> e : m) System.out.println(e);
    }
}
