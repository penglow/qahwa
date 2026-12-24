import java.util.*;
import java.util.stream.*;

class T1GroupingBy {
    static void test(List<String> words) {
        // (a) the target type is known
        Map<Integer, Long> a = words.stream()
            .filter(w -> !w.isEmpty())
            .collect(Collectors.groupingBy(w -> w.length(), TreeMap::new, Collectors.counting()));
        // (b) no target type
        var b = words.stream().collect(Collectors.groupingBy(w -> w.length(), TreeMap::new, Collectors.counting()));
        // (c) an exact method reference as the classifier
        var c = words.stream().collect(Collectors.groupingBy(String::length, TreeMap::new, Collectors.counting()));
        // (d) a raw-looking target with a wildcard
        Map<? extends Number, ?> d =
            words.stream().collect(Collectors.groupingBy(w -> w.length(), TreeMap::new, Collectors.counting()));
    }
}
