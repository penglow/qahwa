// JLS: 15.17.3-310-A, 15.17.3-310-B, 15.17.3-310-C, 15.17.3-310-D, 15.17.3-310-E, 15.17.3-310-F
// Tests: floating remainder is truncating fmod
public class FloatRemainder {
    public static void main(String[] args) {
        double a = 7.5, b = -2, inf = 1 / 0.0, z = -0.0;
        System.out.println(a % b);
        System.out.println(-a % b);
        System.out.println(a % inf);
        System.out.println(z % a);
        System.out.println(inf % a);
        System.out.println(5.5f % 2f);
        System.out.println(1.0 % 0.1);
    }
}
