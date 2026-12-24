// JLS: 4.2.3-220#1, 4.2.3-220#2, 15.15.4-220#1, 15.15.4-220#2, 15.15.4-220-C, 15.18.2-620#2
// Tests: negative zero prints and compares equal to zero
public class NegativeZero {
    public static void main(String[] args) {
        double z = 0.0;
        float f = 0f;
        System.out.println(-z);
        System.out.println(0 - z);
        System.out.println(-f);
        System.out.println(-z == z);
        System.out.println(-z < z);
        System.out.println(1 / -z);
    }
}
