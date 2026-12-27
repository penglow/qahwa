import java.util.HashMap;
import java.util.Map;

/** A map changed during a for loop without a catch. */
class ChangedInLoopUncaught {
    public static void main(String[] args) {
        Map<String, Integer> m = new HashMap<>();
        m.put("a", 1);
        m.put("b", 2);
        m.put("c", 3);
        for (String k : m.keySet()) {
            System.out.println("visit " + k);
            if (k.equals("a")) m.remove("b");
        }
    }
}
