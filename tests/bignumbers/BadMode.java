import java.math.BigDecimal;
class BadMode {
    public static void main(String[] args) {
        System.out.println(BigDecimal.ONE.setScale(1, "HALF_UP"));
    }
}
