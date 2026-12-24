import java.util.*;
import java.util.concurrent.*;

class T4Recursive {
    static <T extends Comparable<T>> T strict(Collection<T> c) { return null; }
    static <T extends Comparable<? super T>> T loose(Collection<? extends T> c) { return null; }
    static <E extends Enum<E>> E first(Class<E> c) { return null; }
    enum Color { RED, GREEN }

    static void test(List<Integer> ints, List<java.sql.Timestamp> dates, List<? extends Integer> wild,
                     List<ScheduledFuture<?>> futures) {
        var a = Collections.max(ints);
        var b = Collections.max(dates);        // Timestamp is Comparable<java.util.Date>
        var c = loose(dates);
        var d = Collections.max(wild);
        var e = Collections.max(futures);      // ScheduledFuture<?> is Comparable<Delayed>
        var f = first(Color.class);
        Collections.sort(dates);
        var g = Collections.max(List.of(1, 2));
        var h = Arrays.asList(1, 2.0);
        var i = Arrays.asList(1, "x");
        var j = List.of(Color.RED, 1);
        List<Number> k = Arrays.asList(1, 2.0);
    }
}
