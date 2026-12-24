import java.math.*;
import java.util.*;
import java.util.concurrent.atomic.*;
import java.util.stream.*;

final class Check {
    static final AtomicLong bad = new AtomicLong(), badParse = new AtomicLong();
    static void d(double v) {
        String a = Num.toString(v), b = Double.toString(v);
        if (!a.equals(b) && bad.incrementAndGet() < 10) System.out.println("double " + b + " got " + a);
    }
    static void f(float v) {
        String a = Num.toString(v), b = Float.toString(v);
        if (!a.equals(b) && bad.incrementAndGet() < 10) System.out.println("float " + b + " got " + a);
    }
    static void p(String s) {
        if (Double.doubleToLongBits(Num.parseDouble(s)) != Double.doubleToLongBits(Double.parseDouble(s))
          || Float.floatToIntBits(Num.parseFloat(s)) != Float.floatToIntBits(Float.parseFloat(s)))
            if (badParse.incrementAndGet() < 10) System.out.println("parse " + s + " got " + Num.parseDouble(s) + " " + Num.parseFloat(s));
    }
    static void both(double v) {
        for (double x : new double[]{v, Math.nextUp(v), Math.nextDown(v)}) { d(x); d(-x); f((float) x); p(Double.toString(x)); }
        float g = (float) v;
        f(Math.nextUp(g)); f(Math.nextDown(g)); p(Float.toString(g));
    }
    static void constants() {
        int wrong = 0;
        for (int e = -330; e <= 330; e++) {
            BigInteger t = BigInteger.TEN.pow(Math.abs(e));
            int l = e >= 0 ? t.bitLength() - 1 : -t.bitLength();
            if (l != Num.log2p10(e)) wrong++;
            int sh = 125 - l;
            BigInteger g = e >= 0 ? (sh >= 0 ? t.shiftLeft(sh) : t.shiftRight(-sh)) : BigInteger.ONE.shiftLeft(sh).divide(t);
            Num.setG(e);
            BigInteger mine = BigInteger.valueOf(Num.gHi).shiftLeft(64).add(new BigInteger(Long.toUnsignedString(Num.gLo)));
            if (!mine.equals(g.add(BigInteger.ONE))) wrong++;
        }
        System.out.println("powers of ten wrong: " + wrong + " of 661");
    }
    public static void main(String[] a) {
        long n = Long.parseLong(a[0]);
        String part = a[1];   // the parts are independent, so run.sh runs them side by side
        SplittableRandom r = new SplittableRandom(20261223);
        long t0 = System.nanoTime();
        if (part.equals("double")) for (long i = 0; i < n; i++) d(Double.longBitsToDouble(r.nextLong()));
        if (part.equals("float")) for (long i = 0; i < n; i++) f(Float.intBitsToFloat(r.nextInt()));
        if (part.equals("special")) {
        constants();
        for (int e = -1074; e <= 1023; e++) both(Math.scalb(1.0, e));
        for (int e = -323; e <= 308; e++) for (int m = 1; m < 100; m++) both(Double.parseDouble(m + "e" + e));
        for (int i = 0; i < 200000; i++) { d(i * Double.MIN_VALUE); f(i * Float.MIN_VALUE); d(i); f(i); d(i / 100.0); f(i / 100f); d(i / 1000.0); }
        both(Double.MAX_VALUE); both(Float.MAX_VALUE); both(0.0); both(Double.MIN_NORMAL); both(Float.MIN_NORMAL);
        both(Double.NaN); both(Double.POSITIVE_INFINITY);
        }
        if (part.equals("parse")) {
        for (long i = 0; i < n / 10; i++) {
            p(Double.toString(Double.longBitsToDouble(r.nextLong())));
            p(Float.toString(Float.intBitsToFloat(r.nextInt())));
            p(r.nextLong(1L << 62) + "e" + r.nextInt(-345, 300));
            p(r.nextInt(100000) + "." + r.nextInt(1000));
        }
        for (int i = 0; i < 20000; i++) {          // exact halfway points, and just beside them
            double v = Double.longBitsToDouble(r.nextLong() & Long.MAX_VALUE);
            float g = Float.intBitsToFloat(r.nextInt() & Integer.MAX_VALUE);
            if (v < 1e300) half(new BigDecimal(v).add(new BigDecimal(Math.nextUp(v))));
            if (g < 1e38f) half(new BigDecimal(g).add(new BigDecimal(Math.nextUp(g))));
            half(new BigDecimal((1L << 53) + r.nextInt(1000)).add(new BigDecimal((1L << 53) + r.nextInt(1000))));
        }
        for (String s : new String[]{"4.9e-324", "2.4703282292062327e-324", "2.4703282292062328e-324", "1.7976931348623157e308",
            "1.7976931348623158e308", "1.7976931348623159e308", "1e400", "1e-400", "0e999999999", " 1.5f ", "-0", ".5", "5."}) p(s);
        }
        System.out.println(part + " (n=" + n + "): mismatches: print " + bad + ", parse " + badParse + ", " + (System.nanoTime() - t0) / 1000000 + " ms");
    }
    static void half(BigDecimal sum) {
        BigDecimal h = sum.divide(BigDecimal.TWO), u = h.ulp().movePointLeft(3);
        p(h.toString()); p(h.add(u).toString()); p(h.subtract(u).toString());
    }
}
