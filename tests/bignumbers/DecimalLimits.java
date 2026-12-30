import java.math.BigDecimal;
import java.math.MathContext;

class DecimalLimits {
    public static void main(String[] args) {
        BigDecimal z = BigDecimal.ZERO;
        try { z.divide(z); } catch (ArithmeticException e) { System.out.println(e.getMessage()); }
        try { z.divide(z, MathContext.DECIMAL64); } catch (ArithmeticException e) { System.out.println(e.getMessage()); }
        try { z.divideToIntegralValue(z); } catch (ArithmeticException e) { System.out.println(e.getMessage()); }
        BigDecimal tiny = z.setScale(Integer.MAX_VALUE);
        BigDecimal large = z.setScale(Integer.MIN_VALUE);
        System.out.println(tiny.multiply(BigDecimal.valueOf(1, 1)).scale());
        System.out.println(large.scaleByPowerOfTen(1).scale());
        System.out.println(tiny.divide(BigDecimal.valueOf(1, -1)).scale());
    }
}
