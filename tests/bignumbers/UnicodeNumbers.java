import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Scanner;

class UnicodeNumbers {
    public static void main(String[] args) {
        System.out.println(new BigDecimal("١.٢"));
        System.out.println(new BigDecimal("１.２e-٠２".toCharArray()));
        System.out.println(new BigDecimal("1e٢"));
        System.out.println(new Scanner("١.٢").nextBigDecimal());
        for (BigInteger n : new BigInteger[] {
            new BigInteger("-٠"), new BigInteger("00０"), new BigInteger("-٠٠", 16),
            new Scanner("-٠").nextBigInteger()
        }) {
            System.out.println(n.signum() + " " + n.equals(BigInteger.ZERO));
            System.out.println(n.bitLength() + " " + n);
        }
    }
}
