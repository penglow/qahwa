import java.util.*;
import java.util.stream.*;

/** DoubleStream factories, numbers and basic statistics. */
class DoubleStreamBasics {
    public static void main(String[] args) {
        System.out.println("empty " + Arrays.toString(DoubleStream.empty().toArray()) + " count " + DoubleStream.empty().count());
        System.out.println("of one " + Arrays.toString(DoubleStream.of(7.5).toArray()));
        System.out.println("of many " + Arrays.toString(DoubleStream.of(1.0, 2.5, 3.0).toArray()));
        System.out.println("of none " + DoubleStream.of().count());

        System.out.println("of zero " + Arrays.toString(DoubleStream.of(-0.0, 0.0).toArray()));
        System.out.println("iterate " + Arrays.toString(DoubleStream.iterate(1.0, x -> x * 2).limit(5).toArray()));
        System.out.println("iterate pred " + Arrays.toString(DoubleStream.iterate(1.0, x -> x < 20, x -> x * 2).toArray()));
        System.out.println("iterate pred none " + DoubleStream.iterate(5.0, x -> x < 3, x -> x + 1).count());
        double[] n = {0};
        System.out.println("generate " + Arrays.toString(DoubleStream.generate(() -> n[0]++ / 2.0).limit(4).toArray()));
        System.out.println("generate empty " + DoubleStream.generate(() -> 1.0).limit(0).count());
        System.out.println("concat " + Arrays.toString(DoubleStream.concat(DoubleStream.of(1.0, 2.0), DoubleStream.of(3.0)).toArray()));
        System.out.println("concat empty " + DoubleStream.concat(DoubleStream.empty(), DoubleStream.of(9.0)).sum()
                + " " + DoubleStream.concat(DoubleStream.empty(), DoubleStream.empty()).count());
        DoubleStream.Builder db = DoubleStream.builder();
        db.accept(3.5);
        db.add(4.5);
        System.out.println("builder " + Arrays.toString(db.build().toArray()));

        System.out.println("sum " + DoubleStream.of(1.0, 2.5, 3.0).sum() + " empty " + DoubleStream.empty().sum());
        System.out.println("count " + DoubleStream.of(1.0, 2.0, 3.0).count() + " one " + DoubleStream.of(9.0).count());
        System.out.println("min max " + DoubleStream.of(3.0, 1.5, 2.0).min() + " " + DoubleStream.of(3.0, 1.5, 2.0).max());
        System.out.println("min max empty " + DoubleStream.empty().min() + " " + DoubleStream.empty().max());
        System.out.println("average empty " + DoubleStream.empty().average());
        System.out.println("average one " + DoubleStream.of(4.0).average() + " many " + DoubleStream.of(1.0, 2.0).average());
        System.out.println("stats empty " + DoubleStream.empty().summaryStatistics());
        System.out.println("stats one " + DoubleStream.of(5.0).summaryStatistics());
        System.out.println("stats many " + DoubleStream.of(1.0, 2.5, 3.0).summaryStatistics());
        System.out.println("boxed " + DoubleStream.of(1.0, 2.5).boxed().toList());
        System.out.println("stats getters " + DoubleStream.of(1.0, 2.0, 6.0).summaryStatistics().getCount()
                + " " + DoubleStream.of(1.0, 2.0, 6.0).summaryStatistics().getSum());
    }
}
