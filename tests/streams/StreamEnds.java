import java.util.*;
import java.util.stream.*;

/** Short-circuit end operations and find/min/max on Stream. */
class StreamEnds {
    public static void main(String[] args) {
        System.out.println("any empty " + Stream.<Integer>empty().anyMatch(x -> true));
        System.out.println("any true " + Stream.of(1, 2, 3).anyMatch(x -> x == 2));
        System.out.println("any false " + Stream.of(1, 2, 3).anyMatch(x -> x > 5));
        System.out.println("all empty " + Stream.<Integer>empty().allMatch(x -> false));
        System.out.println("all true " + Stream.of(2, 4, 6).allMatch(x -> x % 2 == 0));
        System.out.println("all false " + Stream.of(2, 3, 4).allMatch(x -> x % 2 == 0));
        System.out.println("none empty " + Stream.<Integer>empty().noneMatch(x -> true));
        System.out.println("none true " + Stream.of(1, 3, 5).noneMatch(x -> x % 2 == 0));
        System.out.println("none false " + Stream.of(1, 2, 3).noneMatch(x -> x == 2));

        System.out.println("findFirst empty " + Stream.<String>empty().findFirst());
        System.out.println("findFirst one " + Stream.of("a").findFirst());
        System.out.println("findFirst many " + Stream.of("a", "b").findFirst());
        System.out.println("findAny empty " + Stream.<String>empty().findAny());
        System.out.println("findAny one " + Stream.of("a").findAny());
        System.out.println("findAny many " + Stream.of(1, 2, 3).findAny());
        System.out.println("findFirst filtered " + Stream.of(1, 2, 3, 4).filter(x -> x > 2).findFirst());

        System.out.println("min empty " + Stream.<Integer>empty().min(Integer::compare));
        System.out.println("min one " + Stream.of(5).min(Integer::compare));
        System.out.println("min many " + Stream.of(3, 1, 2).min(Integer::compare));
        System.out.println("max empty " + Stream.<Integer>empty().max(Integer::compare));
        System.out.println("max one " + Stream.of(5).max(Integer::compare));
        System.out.println("max many " + Stream.of(3, 1, 2).max(Integer::compare));
        System.out.println("min strings " + Stream.of("bb", "a", "ccc").min(Comparator.comparingInt(String::length)));
        System.out.println("max strings " + Stream.of("bb", "a", "ccc").max(Comparator.comparingInt(String::length)));
        System.out.println("min natural " + Stream.of("b", "a", "c").min(Comparator.naturalOrder()));
        System.out.println("max natural " + Stream.of("b", "a", "c").max(Comparator.naturalOrder()));

        List<Integer> seen = new ArrayList<>();
        boolean found = Stream.of(1, 2, 3, 4, 5).peek(seen::add).anyMatch(x -> x > 2);
        System.out.println("any short " + found + " seen " + seen);
        List<Integer> seenAll = new ArrayList<>();
        boolean all = Stream.of(2, 4, 5, 6).peek(seenAll::add).allMatch(x -> x % 2 == 0);
        System.out.println("all short " + all + " seen " + seenAll);
        System.out.println("toList " + Stream.of(1, 2, 3).toList());
        System.out.println("count filtered " + Stream.of(1, 2, 3, 4).filter(x -> x > 1).count());
    }
}
