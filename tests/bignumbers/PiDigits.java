import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

class PiDigits {
    static BigDecimal atanInv(int x, MathContext mc) {
        BigDecimal term = BigDecimal.ONE.divide(new BigDecimal(x), mc);
        BigDecimal sum = term;
        BigDecimal xx = new BigDecimal(x * x);
        for (int k = 1; k < 400; k++) {
            term = term.divide(xx, mc);
            BigDecimal piece = term.divide(new BigDecimal(2 * k + 1), mc);
            sum = (k & 1) == 0 ? sum.add(piece, mc) : sum.subtract(piece, mc);
        }
        return sum;
    }

    public static void main(String[] args) {
        MathContext mc = new MathContext(110, RoundingMode.HALF_EVEN);
        BigDecimal pi = atanInv(5, mc).multiply(new BigDecimal(4), mc)
            .subtract(atanInv(239, mc), mc).multiply(new BigDecimal(4), mc);
        String s = pi.toPlainString();
        System.out.println(s.substring(0, 42));
        System.out.println(s.length());
    }
}
