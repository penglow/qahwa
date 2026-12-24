import java.util.*;
class T4bad {
    static <T extends Comparable<T>> T strict(Collection<T> c) { return null; }
    static class Plain { }
    static void test(List<java.sql.Timestamp> dates, List<Plain> plain, List<Comparable<?>> any) {
        strict(dates);
        Collections.max(plain);
        Collections.sort(plain);
        Collections.max(any);
        Collections.max(List.of(1, "x"));
    }
}
