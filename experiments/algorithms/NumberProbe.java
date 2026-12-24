import java.util.*;

/** Prints bits, Double.toString, Float.toString and String.format results for check.mjs. */
public class NumberProbe {
    public static void main(String[] args) {
        Random r = new Random(3);
        var out = new StringBuilder();
        for (int i = 0; i < 60000; i++) {
            double d = switch (i % 4) {
                case 0 -> Double.longBitsToDouble(r.nextLong());
                case 1 -> r.nextInt(2000001) / 1000.0 - 1000;
                case 2 -> (r.nextInt(100000) * 2 + 1) / 2000.0;
                default -> i < 4000 ? Double.MIN_VALUE * (i / 4 + 1) : r.nextDouble() * Math.pow(10, r.nextInt(30) - 8);
            };
            if (!Double.isFinite(d)) continue;
            int p = r.nextInt(8);
            out.append(Long.toHexString(Double.doubleToRawLongBits(d))).append(' ').append(d).append(' ').append(p)
               .append(' ').append(String.format(Locale.ROOT, "%." + p + "f", d)).append('\n');
        }
        System.out.print(out);
    }
}
