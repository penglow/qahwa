// Uses: int and long arithmetic, shifts, casts
public class IntegerOverflow {
    static int factorial(int n) { return n <= 1 ? 1 : n * factorial(n - 1); }
    static long lfact(int n) { return n <= 1 ? 1L : n * lfact(n - 1); }
    public static void main(String[] args) {
        for (int i = 10; i <= 22; i += 3) {
            System.out.println(i + " " + factorial(i) + " " + lfact(i));
        }
        System.out.println(Math.abs(Integer.MIN_VALUE));
        System.out.println(Integer.MIN_VALUE / -1);
        System.out.println((byte) 200 + " " + (short) 70000 + " " + (char) 65);
        System.out.println((-16 >> 2) + " " + (-16 >>> 28) + " " + (1 << 33) + " " + (1L << 33));
        System.out.println((int) 3e10 + " " + (long) -3.9 + " " + (int) Double.NaN);
        byte b = 120;
        b += 10;
        int x = 5;
        x = x++ + ++x;
        System.out.println(b + " " + x);
        System.out.println(Integer.toBinaryString(42) + " " + Integer.toHexString(-1));
        System.out.println(Math.pow(2, 10) + " " + Math.sqrt(2) + " " + 7 / 2.0);
    }
}
