import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.HashMap;

class CompareHash {
    public static void main(String[] args) {
        System.out.println(new BigDecimal("2.0").compareTo(new BigDecimal("2.00")));
        System.out.println(new BigDecimal("2.0").equals(new BigDecimal("2.00")));
        System.out.println(BigInteger.TEN.hashCode() + " " + BigInteger.ONE.shiftLeft(32).hashCode());
        System.out.println(new BigDecimal("1.0").hashCode() + " " + new BigDecimal("1.00").hashCode());
        HashMap<BigDecimal, String> m = new HashMap<BigDecimal, String>();
        m.put(new BigDecimal("1.0"), "a");
        System.out.println(m.get(new BigDecimal("1.0")) + " " + m.get(new BigDecimal("1.00")));
        System.out.println(BigInteger.valueOf(-3).min(BigInteger.TWO) + " " + new BigDecimal("1.2").max(new BigDecimal("1.20")));
    }
}
