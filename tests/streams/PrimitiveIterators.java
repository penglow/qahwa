import java.util.*;
import java.util.function.*;
import java.util.stream.*;

/** PrimitiveIterator.OfInt, OfLong and OfDouble: next, hasNext, forEachRemaining, remove. */
class PrimitiveIterators {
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
        PrimitiveIterator.OfInt ints = IntStream.of(1, 2, 3, 4).map(x -> x * 2).iterator();
        System.out.println("int hasNext " + ints.hasNext());
        System.out.println("int nextInt " + ints.nextInt());
        System.out.println("int next " + ints.next());
        System.out.print("int remaining ");
        ints.forEachRemaining((IntConsumer) x -> System.out.print(x + " "));
        System.out.println("hasNext " + ints.hasNext());
        run("int nextInt exhausted", () -> ints.nextInt());
        run("int next on exhausted", () -> ints.next());

        PrimitiveIterator.OfInt intsConsumer = IntStream.of(7, 8, 9).iterator();
        System.out.print("int remaining consumer ");
        intsConsumer.forEachRemaining((Consumer<Integer>) x -> System.out.print(x + " "));
        System.out.println();
        run("int remove", () -> intsConsumer.remove());
        PrimitiveIterator.OfInt emptyInts = IntStream.empty().iterator();
        System.out.println("int empty " + emptyInts.hasNext());
        run("int empty next", () -> emptyInts.nextInt());
        PrimitiveIterator.OfInt limited = IntStream.iterate(1, x -> x + 1).limit(3).iterator();
        int count = 0;
        while (limited.hasNext()) {
            limited.next();
            count++;
        }
        System.out.println("int limited count " + count);

        PrimitiveIterator.OfLong longs = LongStream.of(3L, 1L, 2L).sorted().iterator();
        System.out.println("long hasNext " + longs.hasNext() + " nextLong " + longs.nextLong() + " next " + longs.next());
        System.out.print("long remaining ");
        longs.forEachRemaining((LongConsumer) x -> System.out.print(x + " "));
        System.out.println("hasNext " + longs.hasNext());
        run("long nextLong exhausted", () -> longs.nextLong());
        run("long next on exhausted", () -> longs.next());
        PrimitiveIterator.OfLong longsConsumer = LongStream.of(10L, 20L).iterator();
        System.out.print("long remaining consumer ");
        longsConsumer.forEachRemaining((Consumer<Long>) x -> System.out.print(x + " "));
        System.out.println();
        run("long remove", () -> longsConsumer.remove());
        PrimitiveIterator.OfLong emptyLongs = LongStream.empty().iterator();
        System.out.println("long empty " + emptyLongs.hasNext());
        run("long empty next", () -> emptyLongs.nextLong());

        PrimitiveIterator.OfDouble doubles = DoubleStream.of(1.5, 2.5, 3.5).iterator();
        System.out.println("double hasNext " + doubles.hasNext() + " nextDouble " + doubles.nextDouble() + " next " + doubles.next());
        System.out.print("double remaining ");
        doubles.forEachRemaining((DoubleConsumer) x -> System.out.print(x + " "));
        System.out.println("hasNext " + doubles.hasNext());
        run("double nextDouble exhausted", () -> doubles.nextDouble());
        run("double next on exhausted", () -> doubles.next());
        PrimitiveIterator.OfDouble doublesConsumer = DoubleStream.of(4.5, 5.5).iterator();
        System.out.print("double remaining consumer ");
        doublesConsumer.forEachRemaining((Consumer<Double>) x -> System.out.print(x + " "));
        System.out.println();
        run("double remove", () -> doublesConsumer.remove());
        PrimitiveIterator.OfDouble emptyDoubles = DoubleStream.empty().iterator();
        System.out.println("double empty " + emptyDoubles.hasNext());
        run("double empty next", () -> emptyDoubles.nextDouble());
    }
}
