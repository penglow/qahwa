import java.math.BigInteger;

// Products of a long and a short number, in both orders and with every sign.
public class Lopsided {
    public static void main(String[] args) {
        BigInteger seed = new BigInteger("123456789abcdef0fedcba9876543210ffffffff00000000ffffffff", 16);
        for (int n : new int[] {1, 2, 3, 31, 32, 33, 64, 79, 80, 81, 200}) {
            BigInteger a = seed.pow(9).shiftLeft(3000).subtract(BigInteger.valueOf(n));
            BigInteger b = BigInteger.ONE.shiftLeft(32 * n).subtract(BigInteger.valueOf(n));
            BigInteger p = a.multiply(b);
            System.out.println(n + " " + p.hashCode() + " " + p.bitLength() + " " + p.equals(b.multiply(a)));
            System.out.println(p.divide(b).equals(a) + " " + p.mod(a).signum() + " " + a.negate().multiply(b).add(p).signum()
                + " " + a.negate().multiply(b.negate()).equals(p));
        }
        BigInteger f = BigInteger.ONE;
        for (int i = 2; i <= 500; i++) f = i % 2 == 0 ? f.multiply(BigInteger.valueOf(i)) : BigInteger.valueOf(i).multiply(f);
        System.out.println(f);
        System.out.println(f.multiply(BigInteger.ZERO) + " " + BigInteger.ZERO.multiply(f) + " " + f.multiply(BigInteger.ONE).equals(f));
        try {
            f.multiply(null);
        } catch (NullPointerException e) {
            System.out.println("null");
        }
    }
}
