import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

class Divide {
    public static void main(String[] args) {
        System.out.println(BigDecimal.ONE.divide(new BigDecimal("8")));
        System.out.println(BigDecimal.ONE.divide(new BigDecimal("3"), 10, RoundingMode.HALF_UP));
        System.out.println(BigDecimal.ONE.divide(new BigDecimal("3"), MathContext.DECIMAL32));
        System.out.println(new BigDecimal("10").divideToIntegralValue(new BigDecimal("3")));
        System.out.println(new BigDecimal("10").remainder(new BigDecimal("3")));
        BigDecimal[] qr = new BigDecimal("10").divideAndRemainder(new BigDecimal("3"));
        System.out.println(qr[0] + " " + qr[1]);
        try { BigDecimal.ONE.divide(new BigDecimal("3")); }
        catch (ArithmeticException e) { System.out.println(e.getMessage()); }
    }
}
