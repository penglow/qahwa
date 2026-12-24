// JLS: 4.2.4-350, 15.20.1-200-A, 15.21.1-200-A, 15.21.1-200-A.1
// Tests: every comparison with NaN is false except !=
public class NanComparisons {
    public static void main(String[] args) {
        double n = 0.0 / 0;
        float m = 0f / 0;
        System.out.println(n == n);
        System.out.println(n != n);
        System.out.println(n < 1);
        System.out.println(n <= 1);
        System.out.println(n > 1);
        System.out.println(n >= 1);
        System.out.println(!(n < 1));
        System.out.println(m == m);
    }
}
