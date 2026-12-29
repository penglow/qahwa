import java.util.*;
import java.util.stream.*;

class HugeSortedSource {
    static Stream<Integer> source(long n) {
        return StreamSupport.stream(Spliterators.spliterator(List.of(1).iterator(), n, 0), false);
    }
    public static void main(String[] args) {
        for (long n : new long[]{Integer.MAX_VALUE - 8, Integer.MAX_VALUE, 1L << 32, Long.MAX_VALUE}) {
            try { source(n).sorted().toArray(); }
            catch (Throwable e) { System.out.println(e); }
            try { source(n).mapToInt(x -> x).sorted().toArray(); }
            catch (Throwable e) { System.out.println(e); }
            try { source(n).mapToDouble(x -> x).sorted().toArray(); }
            catch (Throwable e) { System.out.println(e); }
        }
    }
}
