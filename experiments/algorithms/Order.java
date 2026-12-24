import java.util.*;

/** Orders that may differ from one JVM run to the next; run it several times. */
public class Order {
    public static void main(String[] args) {
        var set = Set.of("apple", "banana", "cherry", "date", "elderberry", "fig");
        var map = Map.of(10, 1, 21, 2, 35, 3, 47, 4, 59, 5);
        System.out.println("Set.of=" + set + " Map.of=" + map.keySet() + " new Object()=" + new Object().hashCode());
    }
}
