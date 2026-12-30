import java.math.BigDecimal;
import java.math.RoundingMode;

class Rounding {
    public static void main(String[] args) {
        BigDecimal x = new BigDecimal("1.25");
        for (RoundingMode m : RoundingMode.values()) {
            try {
                System.out.println(m + " " + x.setScale(1, m) + " " + x.negate().setScale(1, m));
            } catch (ArithmeticException e) {
                System.out.println(m + " " + e.getMessage());
            }
        }
        System.out.println(new BigDecimal("2.5").setScale(0, RoundingMode.HALF_EVEN));
        System.out.println(new BigDecimal("3.5").setScale(0, RoundingMode.HALF_EVEN));
    }
}
