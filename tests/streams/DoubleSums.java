import java.util.*;
import java.util.stream.*;

/** DoubleStream sum and statistics where plain addition gives another value. */
class DoubleSums {
    static double loop(double[] values) {
        double sum = 0.0;
        for (double x : values) sum += x;
        return sum;
    }

    public static void main(String[] args) {
        double[] tenths = {0.1, 0.1, 0.1, 0.1, 0.1, 0.1, 0.1, 0.1, 0.1, 0.1};
        System.out.println("tenths loop " + loop(tenths));
        System.out.println("tenths stream " + DoubleStream.of(tenths).sum());
        System.out.println("tenths stats sum " + DoubleStream.of(tenths).summaryStatistics().getSum());
        System.out.println("tenths stats " + DoubleStream.of(tenths).summaryStatistics());
        System.out.println("tenths reduce " + Arrays.stream(tenths).boxed().reduce(0.0, Double::sum));

        double[] small = {0.1, 0.2, 0.3};
        System.out.println("small loop " + loop(small) + " stream " + DoubleStream.of(small).sum());
        System.out.println("small stats " + DoubleStream.of(small).summaryStatistics());

        double[] big = {1e16, 1.0, 1.0, -1e16};
        System.out.println("big loop " + loop(big) + " stream " + DoubleStream.of(big).sum());
        System.out.println("big stats sum " + DoubleStream.of(big).summaryStatistics().getSum());
        System.out.println("big stats " + DoubleStream.of(big).summaryStatistics());
        System.out.println("big simple order " + DoubleStream.of(1e16, 1.0, -1e16).sum());
        System.out.println("big late one " + DoubleStream.of(1e16, -1e16, 1.0).sum());
        System.out.println("big three ones " + DoubleStream.of(1e16, 1.0, 1.0, 1.0, -1e16).sum());

        System.out.println("inf " + DoubleStream.of(Double.POSITIVE_INFINITY, 1.0).sum());
        System.out.println("inf minus inf " + DoubleStream.of(Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY).sum());
        System.out.println("inf neg " + DoubleStream.of(Double.NEGATIVE_INFINITY, -1.0).sum());
        System.out.println("inf stats " + DoubleStream.of(Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY).summaryStatistics());
        System.out.println("inf avg " + DoubleStream.of(Double.POSITIVE_INFINITY, 1.0).average());
        System.out.println("inf avg both " + DoubleStream.of(Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY).average());

        System.out.println("nan sum " + DoubleStream.of(1.0, Double.NaN, 2.0).sum());
        System.out.println("nan min " + DoubleStream.of(1.0, Double.NaN, 2.0).min() + " max " + DoubleStream.of(1.0, Double.NaN).max());
        System.out.println("nan avg " + DoubleStream.of(Double.NaN, 2.0).average());
        System.out.println("nan stats " + DoubleStream.of(1.0, Double.NaN, 2.0).summaryStatistics());
        System.out.println("nan sorted " + DoubleStream.of(1.0, Double.NaN, 0.0).sorted().boxed().toList());
        System.out.println("neg zero sorted " + DoubleStream.of(0.0, -0.0, 1.0).sorted().boxed().toList());
        System.out.println("neg zero min max " + DoubleStream.of(-0.0, 0.0).min() + " " + DoubleStream.of(-0.0, 0.0).max());

        double[] huge = {1e308, 1e308};
        System.out.println("huge loop " + loop(huge) + " stream " + DoubleStream.of(huge).sum());
        System.out.println("huge avg " + DoubleStream.of(huge).average());
        DoubleSummaryStatistics hugeStats = DoubleStream.of(huge).summaryStatistics();
        System.out.println("huge stats count=" + hugeStats.getCount() + " sum=" + hugeStats.getSum()
                + " min=" + hugeStats.getMin() + " max=" + hugeStats.getMax() + " avg=" + hugeStats.getAverage());
        System.out.println("empty sum " + DoubleStream.empty().sum() + " avg " + DoubleStream.empty().average());
        System.out.println("average exact " + DoubleStream.of(1.0, 2.0, 3.0).average() + " " + DoubleStream.of(0.1, 0.2, 0.3).average());
    }
}
