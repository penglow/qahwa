// JLS: 5.1.3-320-A-B#1, 5.1.3-320-A-B-A, 5.1.3-320-A-B-B, 5.1.3-320-B-A, 5.1.3-320-B-B
// Tests: floating casts truncate and saturate
public class FpToIntRounding {
    public static void main(String[] args) {
        double a = 2.9, b = -2.9, big = 1e30, c = 3e9;
        float f = -1e20f;
        System.out.println((int) a);
        System.out.println((int) b);
        System.out.println((int) big);
        System.out.println((long) big);
        System.out.println((int) c);
        System.out.println((long) c);
        System.out.println((int) f);
        System.out.println((byte) c);
        System.out.println((short) -big);
    }
}
