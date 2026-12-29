import java.util.*;
import java.util.function.*;
import java.util.stream.*;

/** Stream.flatMap and Stream.mapMulti, including empty inner streams and null. */
class StreamTransform {
    public static void main(String[] args) {
        System.out.println("flatMap empty " + Stream.<List<Integer>>empty().flatMap(List::stream).toList());
        System.out.println("flatMap one " + Stream.of(List.of(1, 2)).flatMap(List::stream).toList());
        System.out.println("flatMap many " + Stream.of(List.of("a", "bb"), List.of("c"), List.of()).flatMap(List::stream).toList());
        System.out.println("flatMap inner empty " + Stream.of(1, 2, 3).flatMap(i -> Stream.empty()).count());
        System.out.println("flatMap null " + Stream.of(1, 2, 3).flatMap(i -> (Stream<Integer>) null).count());
        System.out.println("flatMap repeat " + Stream.of(1, 2).flatMap(i -> Stream.of(i, i * 10)).toList());
        System.out.println("flatMap limit " + Stream.of(1, 2, 3).flatMap(i -> Stream.of(i * 10 + 1, i * 10 + 2)).limit(3).toList());
        System.out.println("flatMap after filter " + Stream.of(1, 2, 3, 4).filter(i -> i % 2 == 0).flatMap(i -> Stream.of(i, -i)).toList());
        System.out.println("flatMap to list " + Stream.of("ab", "c").flatMap(s -> Arrays.stream(s.split(""))).toList());
        System.out.println("flatMap nested count " + Stream.of(List.of(List.of(1, 2), List.of(3)), List.of(List.of(4)))
                .flatMap(Collection::stream).flatMap(Collection::stream).count());

        List<Integer> single = Stream.of(1, 2, 3).<Integer>mapMulti((x, c) -> c.accept(x)).toList();
        List<Integer> doubled = Stream.of(1, 2, 3).<Integer>mapMulti((x, c) -> {
            c.accept(x);
            c.accept(-x);
        }).toList();
        System.out.println("mapMulti one each " + single);
        System.out.println("mapMulti two each " + doubled);
        List<Integer> some = Stream.of(1, 2, 3, 4).<Integer>mapMulti((x, c) -> {
            if (x % 2 == 0) c.accept(x);
        }).toList();
        System.out.println("mapMulti some " + some);
        List<Integer> none = Stream.of(1, 2, 3).<Integer>mapMulti((x, c) -> { }).toList();
        System.out.println("mapMulti none " + none + " empty " + Stream.<Integer>empty().mapMulti((x, c) -> c.accept(x)).count());
        List<String> strs = Stream.of(1, 2).<String>mapMulti((x, c) -> {
            c.accept("n" + x);
            c.accept("m" + x);
        }).limit(3).toList();
        System.out.println("mapMulti limit " + strs);
    }
}
