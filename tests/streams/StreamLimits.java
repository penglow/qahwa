import java.util.*;
import java.util.stream.*;

/** distinct, sorted, limit, skip, takeWhile and dropWhile on Stream. */
class StreamLimits {
    public static void main(String[] args) {
        System.out.println("distinct empty " + Stream.<Integer>empty().distinct().toList());
        System.out.println("distinct one " + Stream.of(5).distinct().toList());
        System.out.println("distinct many " + Stream.of(1, 2, 1, 3, 2, 1).distinct().toList());
        System.out.println("distinct all same " + Stream.of("a", "a", "a").distinct().toList());

        System.out.println("sorted empty " + Stream.<String>empty().sorted().toList());
        System.out.println("sorted one " + Stream.of("z").sorted().toList());
        System.out.println("sorted natural " + Stream.of("c", "a", "b").sorted().toList());
        System.out.println("sorted ints " + Stream.of(3, 1, 2).sorted().toList());
        System.out.println("sorted comparator " + Stream.of("bb", "a", "ccc").sorted(Comparator.comparingInt(String::length)).toList());
        System.out.println("sorted reverse " + Stream.of(1, 3, 2).sorted(Comparator.reverseOrder()).toList());
        System.out.println("sorted stable " + Stream.of("bb", "aa", "cc").sorted(Comparator.comparingInt(String::length)).toList());

        System.out.println("limit 0 " + Stream.of(1, 2, 3).limit(0).toList());
        System.out.println("limit 1 " + Stream.of(1, 2, 3, 4).limit(1).toList());
        System.out.println("limit more " + Stream.of(1, 2).limit(10).toList());
        System.out.println("limit empty " + Stream.<Integer>empty().limit(2).count());
        System.out.println("skip 0 " + Stream.of(1, 2, 3).skip(0).toList());
        System.out.println("skip 1 " + Stream.of(1, 2, 3, 4).skip(1).toList());
        System.out.println("skip more " + Stream.of(1, 2).skip(5).toList());
        System.out.println("skip limit " + Stream.of(1, 2, 3, 4, 5).skip(1).limit(2).toList());
        System.out.println("limit skip " + Stream.of(1, 2, 3, 4, 5).limit(4).skip(1).toList());

        System.out.println("takeWhile empty " + Stream.<Integer>empty().takeWhile(x -> x < 3).toList());
        System.out.println("takeWhile some " + Stream.of(1, 2, 3, 1).takeWhile(x -> x < 3).toList());
        System.out.println("takeWhile all " + Stream.of(1, 2).takeWhile(x -> x < 10).toList());
        System.out.println("takeWhile none " + Stream.of(5, 1).takeWhile(x -> x < 3).toList());
        System.out.println("dropWhile empty " + Stream.<Integer>empty().dropWhile(x -> x < 3).toList());
        System.out.println("dropWhile some " + Stream.of(1, 2, 3, 1).dropWhile(x -> x < 3).toList());
        System.out.println("dropWhile all " + Stream.of(1, 2).dropWhile(x -> x < 10).toList());
        System.out.println("dropWhile none " + Stream.of(5, 1).dropWhile(x -> x < 3).toList());

        List<Integer> seen = new ArrayList<>();
        List<Integer> peeked = Stream.of(1, 2, 3).peek(seen::add).map(x -> x + 1).toList();
        System.out.println("peek " + peeked + " seen " + seen);
        List<Integer> afterFilter = Stream.of(1, 2, 3).peek(seen::add).filter(x -> x > 2).toList();
        System.out.println("peek after filter " + afterFilter + " seen " + seen);
    }
}
