import java.math.BigDecimal;

class Strings {
    public static void main(String[] args) {
        String[] v = {"0", "0.0", "0.00", "1.2300", "12300", "0.0000123", "1E+2", "1E-7", "0E-7", "-12.30"};
        for (String s : v) {
            BigDecimal d = new BigDecimal(s);
            System.out.println(d + " | " + d.toPlainString() + " | " + d.toEngineeringString() + " | " + d.scale() + " " + d.precision());
        }
        System.out.println(new BigDecimal("1.2300").stripTrailingZeros());
        System.out.println(new BigDecimal("123").movePointLeft(2) + " " + new BigDecimal("1.23").movePointRight(2));
        System.out.println(new BigDecimal("1.23").ulp());
    }
}
