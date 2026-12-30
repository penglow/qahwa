import java.math.BigInteger;

class ContinuedFraction {
    public static void main(String[] args) {
        BigInteger n = BigInteger.valueOf(2);
        BigInteger a = BigInteger.ONE, b = BigInteger.ONE;
        for (int i = 0; i < 20; i++) {
            BigInteger t = a.add(b.multiply(n));
            a = b;
            b = t;
            BigInteger g = a.gcd(b);
            a = a.divide(g);
            b = b.divide(g);
        }
        System.out.println(b + "/" + a);
        System.out.println(b.multiply(b).subtract(n.multiply(a).multiply(a)));
    }
}
