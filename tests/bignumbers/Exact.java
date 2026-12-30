import java.math.BigDecimal;
import java.math.BigInteger;

class Exact {
    public static void main(String[] args) {
        System.out.println(new BigDecimal("123").toBigIntegerExact());
        System.out.println(new BigDecimal("123.00").intValueExact());
        System.out.println(BigInteger.valueOf(127).byteValueExact());
        System.out.println(new BigDecimal("1.20").longValue());
        try { new BigDecimal("1.2").toBigIntegerExact(); } catch (ArithmeticException e) { System.out.println(e.getMessage()); }
        try { BigInteger.valueOf(128).byteValueExact(); } catch (ArithmeticException e) { System.out.println(e.getMessage()); }
        System.out.println(new BigDecimal("0.1").doubleValue());
        System.out.println(new BigInteger("12345678901234567890").doubleValue());
    }
}
