import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.InputMismatchException;
import java.util.Scanner;

class BigNumberIO {
    public static void main(String[] args) {
        for (String text : new String[] {"0.00", "-0.0", "9.99", "0.00009999", "-9.95"}) {
            BigDecimal n = new BigDecimal(text);
            System.out.println(String.format("%.0f %.0E %.2G %g", n, n, n, n));
        }
        for (long value : new long[] {0, -123456, 123456}) {
            BigInteger n = BigInteger.valueOf(value);
            System.out.println(String.format("%#010X %#o %+,012d", n, n, n));
        }
        Scanner s = new Scanner("10 +1,234 -56.75 NaN Infinity 0x1.0p0");
        System.out.println(s.hasNextBigInteger(16) + " " + s.nextBigInteger(10));
        System.out.println(s.nextBigInteger());
        try { s.nextBigInteger(); } catch (InputMismatchException e) { System.out.println(s.nextBigDecimal()); }
        while (s.hasNext()) System.out.println(s.hasNextBigDecimal() + " " + s.next());
    }
}
