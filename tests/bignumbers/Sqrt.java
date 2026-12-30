import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.MathContext;

class Sqrt {
    public static void main(String[] args) {
        System.out.println(BigInteger.valueOf(99).sqrt());
        BigInteger[] sr = BigInteger.valueOf(99).sqrtAndRemainder();
        System.out.println(sr[0] + " " + sr[1]);
        System.out.println(new BigDecimal("2").sqrt(MathContext.DECIMAL64));
        System.out.println(new BigDecimal("2.00").sqrt(MathContext.DECIMAL32));
        System.out.println(new BigDecimal("9.00").sqrt(MathContext.UNLIMITED));
        try { new BigDecimal("-1").sqrt(MathContext.DECIMAL32); }
        catch (ArithmeticException e) { System.out.println(e.getMessage()); }
    }
}
