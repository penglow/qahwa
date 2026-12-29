import java.util.*;
import java.util.function.*;
import java.util.stream.*;

/** The four stream builders: add, accept, build, andThen and their errors. */
class StreamBuilders {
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
        Stream.Builder<String> sb = Stream.builder();
        System.out.println("stream add returns same " + (sb.add("a") == sb));
        sb.add("b").accept("c");
        sb.add("d");
        System.out.println("stream built " + sb.build().toList());
        Stream.Builder<Integer> empty = Stream.builder();
        System.out.println("stream empty " + empty.build().count());

        IntStream.Builder ib = IntStream.builder();
        ib.add(1).accept(2);
        ib.add(3);
        System.out.println("int built " + Arrays.toString(ib.build().toArray()));
        IntStream.Builder iempty = IntStream.builder();
        System.out.println("int empty " + iempty.build().sum());

        LongStream.Builder lb = LongStream.builder();
        lb.accept(10L);
        lb.add(20L);
        System.out.println("long built " + Arrays.toString(lb.build().toArray()));
        LongStream.Builder lempty = LongStream.builder();
        System.out.println("long empty " + lempty.build().count());

        DoubleStream.Builder db = DoubleStream.builder();
        db.add(0.5).accept(1.5);
        System.out.println("double built " + Arrays.toString(db.build().toArray()));
        DoubleStream.Builder dempty = DoubleStream.builder();
        System.out.println("double empty " + dempty.build().average());

        Stream.Builder<String> sb2 = Stream.builder();
        Consumer<String> after = sb2.andThen(s -> System.out.print("after " + s + " "));
        after.accept("x");
        System.out.println("stream andThen " + sb2.build().toList());
        IntStream.Builder ib2 = IntStream.builder();
        IntConsumer iafter = ib2.andThen(x -> System.out.print("iafter " + x + " "));
        iafter.accept(4);
        System.out.println("int andThen " + ib2.build().sum());
        LongStream.Builder lb2 = LongStream.builder();
        LongConsumer lafter = lb2.andThen(x -> System.out.print("lafter " + x + " "));
        lafter.accept(5L);
        System.out.println("long andThen " + lb2.build().sum());
        DoubleStream.Builder db2 = DoubleStream.builder();
        DoubleConsumer dafter = db2.andThen(x -> System.out.print("dafter " + x + " "));
        dafter.accept(2.5);
        System.out.println("double andThen " + db2.build().sum());

        run("stream add after build", () -> {
            Stream.Builder<Integer> b = Stream.builder();
            b.add(1);
            b.build();
            b.add(2);
        });
        run("stream build twice", () -> {
            Stream.Builder<Integer> b = Stream.builder();
            b.build();
            b.build();
        });
        run("stream accept after build", () -> {
            Stream.Builder<Integer> b = Stream.builder();
            b.build();
            b.accept(2);
        });
        run("int add after build", () -> {
            IntStream.Builder b = IntStream.builder();
            b.accept(1);
            b.build();
            b.add(2);
        });
        run("long add after build", () -> {
            LongStream.Builder b = LongStream.builder();
            b.accept(1L);
            b.build();
            b.add(2L);
        });
        run("double build twice", () -> {
            DoubleStream.Builder b = DoubleStream.builder();
            b.accept(1.0);
            b.build();
            b.build();
        });
    }
}
