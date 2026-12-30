import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.stream.Stream;

class StreamSum {
    public static void main(String[] args) {
        BigInteger s = Stream.of(1, 2, 3, 4, 5).map(n -> BigInteger.valueOf(n)).reduce(BigInteger.ZERO, (a, b) -> a.add(b));
        System.out.println(s);
        BigDecimal t = Stream.of("1.1", "2.2", "3.3").map(n -> new BigDecimal(n)).reduce(BigDecimal.ZERO, (a, b) -> a.add(b));
        System.out.println(t);
    }
}
