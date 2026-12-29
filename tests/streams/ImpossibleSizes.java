import java.util.*;
import java.util.stream.*;

class ImpossibleSizes {
    static Stream<Integer> source(long size) {
        return StreamSupport.stream(Spliterators.spliterator(List.of(1, 2).iterator(), size, 0), false);
    }
    public static void main(String[] args) {
        for (long n : new long[]{-1, -5, 0, 1, 3, Long.MAX_VALUE}) {
            System.out.println(source(n).count());
            System.out.println(source(n).skip(1).count());
            System.out.println(Stream.concat(source(n), source(n)).count());
            if (n < 0) {
                System.out.println(source(n).limit(2).toList());
                System.out.println(source(n).skip(1).toArray().length);
            }
        }
    }
}
