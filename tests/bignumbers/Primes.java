import java.math.BigInteger;
import java.util.Random;

class Primes {
    public static void main(String[] args) {
        System.out.println(BigInteger.valueOf(97).isProbablePrime(20));
        System.out.println(BigInteger.valueOf(561).isProbablePrime(20));
        System.out.println(BigInteger.valueOf(100).nextProbablePrime());
        Random r = new Random(1);
        System.out.println(BigInteger.probablePrime(32, r));
        System.out.println(new BigInteger(32, 10, new Random(2)));
        System.out.println(new BigInteger(40, new Random(3)));
    }
}
