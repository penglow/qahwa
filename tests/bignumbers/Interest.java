import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

class Interest {
    public static void main(String[] args) {
        BigDecimal amount = new BigDecimal("1000.00");
        BigDecimal rate = new BigDecimal("1.035");
        for (int year = 1; year <= 10; year++) {
            amount = amount.multiply(rate).setScale(2, RoundingMode.HALF_UP);
            System.out.println(year + " " + amount);
        }
        System.out.println(amount.round(new MathContext(4)));
    }
}
