import java.math.BigInteger;

class GcdMod {
    public static void main(String[] args) {
        BigInteger a = new BigInteger("12345678901234567890");
        BigInteger b = new BigInteger("98765432109876543210");
        System.out.println(a.gcd(b));
        System.out.println(a.mod(BigInteger.valueOf(97)));
        System.out.println(a.negate().mod(BigInteger.valueOf(97)));
        System.out.println(BigInteger.valueOf(3).modInverse(BigInteger.valueOf(11)));
        System.out.println(a.divideAndRemainder(b)[0] + " " + a.divideAndRemainder(b)[1]);
        System.out.println(a.remainder(b.negate()));
    }
}
