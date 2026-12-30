import java.math.BigInteger;

class RsaSmall {
    public static void main(String[] args) {
        BigInteger p = BigInteger.valueOf(61), q = BigInteger.valueOf(53);
        BigInteger n = p.multiply(q);
        BigInteger phi = p.subtract(BigInteger.ONE).multiply(q.subtract(BigInteger.ONE));
        BigInteger e = BigInteger.valueOf(17);
        BigInteger d = e.modInverse(phi);
        BigInteger msg = BigInteger.valueOf(65);
        BigInteger c = msg.modPow(e, n);
        BigInteger m = c.modPow(d, n);
        System.out.println(n + " " + d + " " + c + " " + m);
    }
}
