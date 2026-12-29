import java.util.*;
import java.util.function.*;

/** Int, Long and Double summary statistics: accept, combine, constructors and getters. */
class SummaryStatistics {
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
        IntSummaryStatistics ie = new IntSummaryStatistics();
        System.out.println("int empty " + ie.toString() + " avg " + ie.getAverage() + " count " + ie.getCount()
                + " sum " + ie.getSum() + " min " + ie.getMin() + " max " + ie.getMax());
        IntSummaryStatistics is = new IntSummaryStatistics();
        is.accept(5);
        is.accept(1);
        is.accept(3);
        System.out.println("int accepted " + is + " avg " + is.getAverage());
        IntSummaryStatistics is2 = new IntSummaryStatistics();
        is2.accept(8);
        is2.accept(2);
        is.combine(is2);
        System.out.println("int combined " + is);
        IntSummaryStatistics ic = new IntSummaryStatistics(2, 1, 5, 6);
        System.out.println("int constructed " + ic + " avg " + ic.getAverage() + " count " + ic.getCount());
        IntSummaryStatistics isame = new IntSummaryStatistics();
        System.out.println("int equals " + is.equals(is) + " " + is.equals(isame) + " hash stable " + (is.hashCode() == is.hashCode()));
        run("int negative count", () -> new IntSummaryStatistics(-1, 1, 2, 3));
        run("int min over max", () -> new IntSummaryStatistics(1, 2, 1, 3));
        IntSummaryStatistics iand = new IntSummaryStatistics();
        IntConsumer iafter = iand.andThen(x -> System.out.print("iafter " + x + " "));
        iafter.accept(4);
        System.out.println("int andThen " + iand);

        LongSummaryStatistics le = new LongSummaryStatistics();
        System.out.println("long empty " + le.toString() + " avg " + le.getAverage() + " count " + le.getCount()
                + " sum " + le.getSum() + " min " + le.getMin() + " max " + le.getMax());
        LongSummaryStatistics ls = new LongSummaryStatistics();
        ls.accept(5_000_000_000L);
        ls.accept(1_000_000_000L);
        System.out.println("long accepted " + ls + " avg " + ls.getAverage());
        LongSummaryStatistics ls2 = new LongSummaryStatistics();
        ls2.accept(3_000_000_000L);
        ls.combine(ls2);
        System.out.println("long combined " + ls);
        LongSummaryStatistics lc = new LongSummaryStatistics(2, 1L, 5L, 6L);
        System.out.println("long constructed " + lc + " avg " + lc.getAverage() + " count " + lc.getCount());
        LongSummaryStatistics leq = new LongSummaryStatistics();
        System.out.println("long equals " + ls.equals(ls) + " " + ls.equals(leq) + " hash stable " + (ls.hashCode() == ls.hashCode()));
        run("long negative count", () -> new LongSummaryStatistics(-1, 1L, 2L, 3L));
        run("long min over max", () -> new LongSummaryStatistics(1, 2L, 1L, 3L));
        LongSummaryStatistics land = new LongSummaryStatistics();
        LongConsumer lafter = land.andThen((LongConsumer) x -> System.out.print("lafter " + x + " "));
        IntConsumer iafterLong = land.andThen((IntConsumer) x -> System.out.print("iafterLong " + x + " "));
        lafter.accept(6L);
        iafterLong.accept(2);
        System.out.println("long andThen " + land);

        DoubleSummaryStatistics de = new DoubleSummaryStatistics();
        System.out.println("double empty " + de.toString() + " avg " + de.getAverage() + " count " + de.getCount()
                + " sum " + de.getSum() + " min " + de.getMin() + " max " + de.getMax());
        DoubleSummaryStatistics ds = new DoubleSummaryStatistics();
        ds.accept(2.5);
        ds.accept(0.5);
        ds.accept(1.5);
        System.out.println("double accepted " + ds + " avg " + ds.getAverage() + " sum " + ds.getSum());
        DoubleSummaryStatistics ds2 = new DoubleSummaryStatistics();
        ds2.accept(3.5);
        ds.combine(ds2);
        System.out.println("double combined " + ds + " min " + ds.getMin() + " max " + ds.getMax());
        DoubleSummaryStatistics dc = new DoubleSummaryStatistics(2, 1.5, 4.5, 6.0);
        System.out.println("double constructed " + dc + " avg " + dc.getAverage() + " count " + dc.getCount());
        DoubleSummaryStatistics dnan = new DoubleSummaryStatistics();
        dnan.accept(1.0);
        dnan.accept(Double.NaN);
        System.out.println("double nan " + dnan + " avg " + dnan.getAverage()
                + " min " + dnan.getMin() + " max " + dnan.getMax() + " sum " + dnan.getSum());
        DoubleSummaryStatistics deq = new DoubleSummaryStatistics();
        System.out.println("double equals " + ds.equals(ds) + " " + ds.equals(deq) + " hash stable " + (ds.hashCode() == ds.hashCode()));
        run("double negative count", () -> new DoubleSummaryStatistics(-1, 1.0, 2.0, 3.0));
        run("double min over max", () -> new DoubleSummaryStatistics(1, 2.0, 1.0, 3.0));
        DoubleSummaryStatistics dand = new DoubleSummaryStatistics();
        DoubleConsumer dafter = dand.andThen(x -> System.out.print("dafter " + x + " "));
        dafter.accept(2.5);
        System.out.println("double andThen " + dand);
    }
}
