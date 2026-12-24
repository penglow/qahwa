// JLS: 5.1.3-320-A-A, 5.1.3-320-A-C-A, 5.1.3-320-A-C-B, 5.1.3-320-B-B, 5.1.3-330#3
// Tests: NaN and infinities cast to integers
public class FpToIntSpecial {
    public static void main(String[] args) {
        double n = 0.0 / 0, p = 1 / 0.0, m = -p;
        for (int k = 0; k < 3; k++) {
            double d = k == 0 ? n : k == 1 ? p : m;
            System.out.println((int) d);
            System.out.println((long) d);
            System.out.println((byte) d);
            System.out.println((short) d);
            System.out.println((int) (char) d);
            System.out.println((float) d);
        }
    }
}
