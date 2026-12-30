import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.MathContext;
import java.math.RoundingMode;

class Failures {
    static void show(Runnable r) {
        try { r.run(); System.out.println("ok"); }
        catch (Throwable t) { System.out.println(t.getClass().getSimpleName() + ": " + t.getMessage()); }
    }
    public static void main(String[] args) {
        show(() -> BigInteger.ONE.divide(BigInteger.ZERO));
        show(() -> BigInteger.ONE.mod(BigInteger.ZERO));
        show(() -> BigInteger.TWO.modInverse(BigInteger.valueOf(4)));
        show(() -> new BigInteger(""));
        show(() -> new BigDecimal(""));
        show(() -> BigDecimal.ONE.divide(BigDecimal.ZERO));
        show(() -> new BigDecimal("1.23").setScale(1));
        show(() -> new MathContext(-1));
        show(() -> RoundingMode.valueOf(9));
        show(() -> BigInteger.ONE.add(null));
        show(() -> new BigDecimal((String) null));
    }
}
