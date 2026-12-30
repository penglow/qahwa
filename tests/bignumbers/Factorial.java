import java.math.BigInteger;

class Factorial {
    public static void main(String[] args) {
        BigInteger n = BigInteger.ONE;
        for (int i = 2; i <= 100; i++) n = n.multiply(BigInteger.valueOf(i));
        System.out.println(n);
        System.out.println(n.bitLength() + " " + n.toString().length());
    }
}
