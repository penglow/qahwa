// JLS: 4.2.4-310, 15.18.2-320, 15.18.2-500-I.1, 15.18.2-500-I.2#1
// Tests: float arithmetic rounds to float at each step
public class FloatPrecision {
    public static void main(String[] args) {
        float f = 16777216f;
        System.out.println(f + 1 + 1);
        System.out.println(0.1f + 0.2f);
        System.out.println(0.1 + 0.2);
        System.out.println(0.1f == 0.1);
        System.out.println(1e38f * 10);
        System.out.println(1e308 * 10);
    }
}
