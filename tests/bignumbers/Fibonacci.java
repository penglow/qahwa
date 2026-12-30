import java.math.BigInteger;

class Fibonacci {
    public static void main(String[] args) {
        BigInteger a = BigInteger.ZERO, b = BigInteger.ONE;
        for (int i = 0; i < 200; i++) {
            BigInteger t = a.add(b);
            a = b;
            b = t;
        }
        System.out.println(a);
        System.out.println(a.mod(BigInteger.valueOf(1000000007)));
    }
}
