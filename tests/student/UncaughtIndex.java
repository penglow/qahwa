// Uses: uncaught ArrayIndexOutOfBoundsException, off-by-one
import java.util.*;
public class UncaughtIndex {
    static int sum(int[] a) {
        int s = 0;
        for (int i = 0; i <= a.length; i++) {
            s += a[i];
            System.out.println("i=" + i + " s=" + s);
        }
        return s;
    }
    static double mean(int[] a) {
        return (double) sum(a) / a.length;
    }
    public static void main(String[] args) {
        int[] scores = new int[5];
        for (int i = 0; i < scores.length; i++) {
            scores[i] = (i + 1) * 17 % 11;
        }
        System.out.println(Arrays.toString(scores));
        System.out.println(mean(scores));
    }
}
