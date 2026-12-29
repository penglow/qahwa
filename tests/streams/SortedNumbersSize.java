import java.util.*;
import java.util.stream.*;

class SortedNumbersSize {
    static Stream<Integer> source(int n) {
        return StreamSupport.stream(Spliterators.spliterator(List.of(3, 2, 1).iterator(), n, 0), false);
    }
    public static void main(String[] args) {
        for (int n = 0; n <= 4; n++) {
            try { System.out.println(source(n).mapToInt(x -> x).sorted().sum()); }
            catch (Exception e) { System.out.println(e); }
            try { System.out.println(source(n).mapToLong(x -> x).sorted().findFirst()); }
            catch (Exception e) { System.out.println(e); }
            try { System.out.println(source(n).mapToDouble(x -> x).sorted().sum()); }
            catch (Exception e) { System.out.println(e); }
            System.out.println(source(n).filter(x -> true).mapToInt(x -> x).sorted().sum());
        }
    }
}
