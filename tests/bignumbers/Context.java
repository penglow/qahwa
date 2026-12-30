import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

class Context {
    public static void main(String[] args) {
        System.out.println(MathContext.DECIMAL32);
        System.out.println(MathContext.DECIMAL64.getPrecision() + " " + MathContext.DECIMAL128.getRoundingMode());
        System.out.println(new MathContext("precision=5 roundingMode=HALF_UP"));
        System.out.println(new MathContext(5).equals(new MathContext(5, RoundingMode.HALF_UP)));
        System.out.println(new BigDecimal("1.2345").add(new BigDecimal("6.789"), new MathContext(3)));
        System.out.println(new BigDecimal("2").pow(10, MathContext.DECIMAL32));
        System.out.println(new BigDecimal("2").pow(-3, MathContext.DECIMAL32));
        System.out.println(RoundingMode.valueOf(4) + " " + RoundingMode.valueOf("DOWN"));
    }
}
