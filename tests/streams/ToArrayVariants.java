import java.util.*;
import java.util.function.*;
import java.util.stream.*;

/** toArray() and toArray(IntFunction) on reference and primitive streams. */
class ToArrayVariants {
    static void run(String name, Runnable r) {
        System.out.print(name + ": ");
        try {
            r.run();
            System.out.println();
        } catch (Throwable e) {
            System.out.println(e);
        }
    }

    public static void main(String[] args) {
        Object[] objects = Stream.of("a", "b").toArray();
        System.out.println("no arg " + Arrays.toString(objects) + " length " + objects.length);
        System.out.println("no arg empty " + Stream.empty().toArray().length);
        Object[] withNull = Stream.of("a", null).toArray();
        System.out.println("no arg null " + Arrays.toString(withNull));
        System.out.println("int no arg " + Arrays.toString(Stream.of(1, 2).toArray()));
        System.out.println("one no arg " + Arrays.toString(Stream.of(9).toArray()));

        String[] strings = Stream.of("x", "y", "z").toArray(String[]::new);
        System.out.println("typed " + Arrays.toString(strings) + " " + strings.getClass().getSimpleName());
        Integer[] integers = Stream.of(1, 2).toArray(Integer[]::new);
        System.out.println("typed int " + Arrays.toString(integers));
        String[] emptyTyped = Stream.<String>empty().toArray(String[]::new);
        System.out.println("typed empty " + emptyTyped.length);

        String[] sized = Stream.of("a", "b").toArray(n -> {
            System.out.println("generator size " + n);
            return new String[n];
        });
        System.out.println("sized result " + Arrays.toString(sized));
        String[] filtered = Stream.of("a", "bb", "c").filter(s -> s.length() == 1).toArray(n -> {
            System.out.println("filtered size " + n);
            return new String[n];
        });
        System.out.println("filtered result " + Arrays.toString(filtered));

        run("wrong component type", () -> System.out.println(Arrays.toString(Stream.of(1, 2).toArray(String[]::new))));
        run("array too small", () -> System.out.println(Arrays.toString(Stream.of(1, 2).toArray(n -> new Integer[1]))));
        run("unsized larger array", () -> System.out.println(Arrays.toString(Stream.of(1, 2).filter(x -> true).toArray(n -> new Integer[5]))));

        System.out.println("int toArray " + Arrays.toString(IntStream.of(1, 2, 3).toArray()));
        System.out.println("int empty array " + Arrays.toString(IntStream.empty().toArray()));
        System.out.println("long toArray " + Arrays.toString(LongStream.of(1L, 2L).toArray()));
        System.out.println("double toArray " + Arrays.toString(DoubleStream.of(1.5, 2.5).toArray()));
        System.out.println("primitive one " + Arrays.toString(IntStream.of(7).toArray()));
    }
}
