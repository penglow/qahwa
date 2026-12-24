// JLS: 15.17.2-210#1, 15.17.2-210#2, 15.17.3-210
// Tests: MIN_VALUE / -1 overflows and % -1 is zero
public class MinDivMinusOne {
    public static void main(String[] args) {
        int i = -2147483648, m = -1;
        long l = -9223372036854775808L, n = -1;
        System.out.println(i / m);
        System.out.println(i % m);
        System.out.println(l / n);
        System.out.println(l % n);
    }
}
