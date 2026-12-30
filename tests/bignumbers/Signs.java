import java.math.BigDecimal;
import java.math.BigInteger;

class Signs {
    public static void main(String[] args) {
        BigInteger a = BigInteger.valueOf(-17), b = BigInteger.valueOf(5);
        System.out.println(a.add(b) + " " + a.subtract(b) + " " + a.multiply(b) + " " + a.divide(b) + " " + a.remainder(b));
        System.out.println(a.abs() + " " + a.negate() + " " + a.signum());
        BigDecimal x = new BigDecimal("-1.20"), y = new BigDecimal("0.30");
        System.out.println(x.add(y) + " " + x.subtract(y) + " " + x.multiply(y));
        System.out.println(x.abs() + " " + x.negate() + " " + x.plus() + " " + x.signum());
        System.out.println(x.toBigInteger() + " " + x.intValue());
    }
}
