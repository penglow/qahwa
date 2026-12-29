import java.util.*;
import java.util.stream.*;

/** onClose handlers, close order and inner streams of flatMap. */
class StreamClose {
    public static void main(String[] args) {
        System.out.print("order: ");
        Stream<Integer> s = Stream.of(1)
                .onClose(() -> System.out.print("c1 "))
                .map(x -> x + 1)
                .onClose(() -> System.out.print("c2 "));
        s.close();
        s.close();
        System.out.println("done");

        Stream<Integer> same = Stream.of(1);
        System.out.println("onClose returns same " + (same.onClose(() -> { }) == same));
        same.close();

        System.out.print("close unused: ");
        Stream<String> unused = Stream.of("a", "b").onClose(() -> System.out.print("closed "));
        unused.close();

        Stream<Integer> noAuto = Stream.of(1).onClose(() -> System.out.print("after "));
        System.out.println("terminal: " + noAuto.toList());
        noAuto.close();

        System.out.print("close throws: ");
        Stream<Integer> bad = Stream.of(1)
                .onClose(() -> { throw new RuntimeException("a"); })
                .onClose(() -> { throw new RuntimeException("b"); });
        try {
            bad.close();
        } catch (RuntimeException e) {
            System.out.println(e + " " + Arrays.toString(e.getSuppressed()));
        }
        bad.close();

        System.out.print("flatMap close: ");
        List<Integer> out = Stream.of(1, 2, 3)
                .flatMap(i -> Stream.of(i * 10, i * 10 + 1, i * 10 + 2).onClose(() -> System.out.print("close" + i + " ")))
                .limit(4)
                .toList();
        System.out.println(out);

        System.out.print("primitive close: ");
        IntStream ints = IntStream.of(1, 2).onClose(() -> System.out.print("int "));
        ints.close();
        ints.close();
        LongStream longs = LongStream.of(1L).onClose(() -> System.out.print("long "));
        longs.close();
        DoubleStream doubles = DoubleStream.of(1.0).onClose(() -> System.out.print("double "));
        doubles.close();
        System.out.println();

        System.out.print("onClose after close: ");
        Stream<Integer> closed = Stream.of(1);
        closed.close();
        try {
            closed.onClose(() -> { });
        } catch (IllegalStateException e) {
            System.out.println(e);
        }
    }
}
