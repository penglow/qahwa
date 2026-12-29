package java.util;

public class DoubleSummaryStatistics implements DoubleConsumer {
    private long count;
    private final Kahan sum = new Kahan();
    private double min = Double.POSITIVE_INFINITY;
    private double max = Double.NEGATIVE_INFINITY;

    public DoubleSummaryStatistics() { }

    public DoubleSummaryStatistics(long count, double min, double max, double sum) {
        if (count < 0) Fail.argument("Negative count value"); //@114
        if (count > 0) {
            if (min > max) Fail.argument("Minimum greater than maximum"); //@117
            boolean a = Double.isNaN(min), b = Double.isNaN(max), c = Double.isNaN(sum);
            if ((a || b || c) && !(a && b && c)) Fail.argument("Some, not all, of the minimum, maximum, or sum is NaN"); //@122
            this.count = count;
            this.min = min;
            this.max = max;
            this.sum.sum = sum;
            this.sum.plain = sum;
        }
    }

    public void accept(double value) {
        ++count;
        sum.add(value);
        min = Math.min(min, value);
        max = Math.max(max, value);
    }

    public void combine(DoubleSummaryStatistics other) {
        long otherCount = other.count; //@156
        double otherSum = other.sum.sum, otherRest = other.sum.rest;
        double plain = sum.plain + other.sum.plain;
        count += otherCount;
        sum.add(otherSum);
        sum.add(otherRest);
        sum.plain = plain;
        min = Math.min(min, other.min);
        max = Math.max(max, other.max);
    }

    public final long getCount() { return count; }
    public final double getSum() { return sum.total(); }
    public final double getMin() { return min; }
    public final double getMax() { return max; }
    public final double getAverage() { return count > 0 ? getSum() / count : 0.0; }

    public String toString() {
        return getClass().getSimpleName() + "{count=" + count + ", sum=" + Fixed.of(getSum()) + ", min=" + Fixed.of(min) + ", average=" + Fixed.of(getAverage()) + ", max=" + Fixed.of(max) + "}";
    }
}
