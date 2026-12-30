import java.math.BigDecimal;
import java.math.RoundingMode;

class Money {
    public static void main(String[] args) {
        BigDecimal price = new BigDecimal("19.99");
        BigDecimal qty = new BigDecimal("3");
        BigDecimal tax = new BigDecimal("0.0825");
        BigDecimal net = price.multiply(qty);
        BigDecimal total = net.add(net.multiply(tax)).setScale(2, RoundingMode.HALF_EVEN);
        System.out.println(net + " " + total);
        System.out.println(total.subtract(new BigDecimal("50.00")));
        System.out.println(new BigDecimal("0.10").add(new BigDecimal("0.20")));
    }
}
