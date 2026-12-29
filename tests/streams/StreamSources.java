import java.util.*;
import java.util.function.*;
import java.util.stream.*;

/** Stream.iterate, generate, concat, ofNullable and builder creation. */
class StreamSources {
    public static void main(String[] args) {
        System.out.println("ofNullable null " + Stream.ofNullable(null).count() + " " + Stream.ofNullable(null).toList());
        System.out.println("ofNullable value " + Stream.ofNullable("x").toList() + " " + Stream.ofNullable(5).map(x -> x + 1).toList());
        System.out.println("ofNullable empty map " + Stream.ofNullable(null).map(x -> 1).count());

        System.out.println("iterate " + Stream.iterate(1, x -> x * 2).limit(6).toList());
        System.out.println("iterate one " + Stream.iterate(9, x -> x + 1).limit(1).toList());
        System.out.println("iterate string " + Stream.iterate("a", s -> s + "b").limit(4).toList());
        System.out.println("iterate pred " + Stream.iterate(1, x -> x < 20, x -> x * 2).toList());
        System.out.println("iterate pred first false " + Stream.iterate(5, x -> x < 3, x -> x + 1).toList());
        System.out.println("iterate pred one " + Stream.iterate(1, x -> x < 2, x -> x + 1).toList());
        System.out.println("iterate null " + Stream.iterate((String) null, x -> null).limit(2).toList());

        int[] n = {0};
        System.out.println("generate " + Stream.generate(() -> n[0]++).limit(4).toList());
        int[] m = {10};
        System.out.println("generate filter " + Stream.generate(() -> m[0]++).filter(x -> x % 2 == 1).limit(3).toList());
        System.out.println("generate empty " + Stream.generate(() -> 1).limit(0).count());

        System.out.println("concat " + Stream.concat(Stream.of(1, 2), Stream.of(3, 4)).toList());
        System.out.println("concat first empty " + Stream.concat(Stream.<Integer>empty(), Stream.of(5)).toList());
        System.out.println("concat second empty " + Stream.concat(Stream.of(5), Stream.<Integer>empty()).toList());
        System.out.println("concat both empty " + Stream.concat(Stream.<String>empty(), Stream.<String>empty()).count());
        System.out.println("concat one each " + Stream.concat(Stream.of("a"), Stream.of("b")).toList());
        System.out.println("concat strings " + Stream.concat(Stream.of("x", "y"), Stream.of("z")).map(String::toUpperCase).toList());

        Stream.Builder<String> b = Stream.builder();
        b.add("a").add("b");
        System.out.println("builder " + b.build().toList());
        Stream.Builder<Integer> emptyBuilder = Stream.builder();
        System.out.println("builder empty " + emptyBuilder.build().count());
    }
}
