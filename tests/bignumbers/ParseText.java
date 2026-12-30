import java.math.BigDecimal;
import java.math.BigInteger;

class ParseText {
    public static void main(String[] args) {
        System.out.println(new BigInteger("123456789012345678901234567890"));
        System.out.println(new BigInteger("-ff", 16));
        System.out.println(new BigInteger("777", 8));
        System.out.println(new BigDecimal("1.2300"));
        System.out.println(new BigDecimal("1.23e-4"));
        System.out.println(new BigDecimal("+0.00"));
        try { new BigInteger("12x"); } catch (NumberFormatException e) { System.out.println(e.getMessage()); }
        try { new BigDecimal("1.2.3"); } catch (NumberFormatException e) { System.out.println(e.getMessage()); }
    }
}
