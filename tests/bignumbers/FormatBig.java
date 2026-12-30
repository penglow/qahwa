import java.math.BigDecimal;
import java.math.BigInteger;

class FormatBig {
    public static void main(String[] args) {
        BigInteger n = new BigInteger("12345678901234567890");
        System.out.println(String.format("%d %,d %x %o", n, n, n, n));
        System.out.println(String.format("%#x %+d %(d", n.negate(), n, n.negate()));
        BigDecimal d = new BigDecimal("1234.56789");
        System.out.println(String.format("%f %.2f %e %g %s", d, d, d, d, d));
        System.out.println(String.format("%+.3f %,(.2f", d.negate(), d));
    }
}
