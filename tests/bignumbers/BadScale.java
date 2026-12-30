import java.math.BigDecimal;
class BadScale {
    public static void main(String[] args) {
        System.out.println(BigDecimal.ONE.setScale("2"));
    }
}
