import java.util.*;
import java.util.function.*;
final class Bench {
    static int sink;
    static void time(String name, Runnable r, int n) {
        double[] t = new double[15];
        for (int i = 0; i < t.length; i++) { long s = System.nanoTime(); r.run(); t[i] = (System.nanoTime() - s) / (double) n; }
        Arrays.sort(t);
        System.out.printf("%-34s min %6.0f  median %6.0f ns%n", name, t[0], t[7]);
    }
    public static void main(String[] a) {
        int n = 50000;
        SplittableRandom r = new SplittableRandom(1);
        double[] any = new double[n], cents = new double[n], one = new double[n];
        String[] text = new String[n];
        for (int i = 0; i < n; i++) {
            any[i] = Double.longBitsToDouble(r.nextLong()); cents[i] = r.nextInt(1000000) / 100.0;
            one[i] = r.nextDouble(1, 2); text[i] = Double.toString(cents[i]);
        }
        double[][] sets = {any, cents, one};
        String[] names = {"random bits", "cents", "same power of ten"};
        for (int j = 0; j < 3; j++) {
            double[] s = sets[j];
            time("print " + names[j] + ", Num", () -> { for (double v : s) sink += Num.toString(v).length(); }, n);
            time("print " + names[j] + ", JDK", () -> { for (double v : s) sink += Double.toString(v).length(); }, n);
        }
        time("parse cents, Num", () -> { for (String s : text) sink += (int) Num.parseDouble(s); }, n);
        time("parse cents, JDK", () -> { for (String s : text) sink += (int) Double.parseDouble(s); }, n);
    }
}
