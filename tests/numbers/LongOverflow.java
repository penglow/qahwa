// JLS: 15.18.2-400#1, 15.17.1-200#1, 15.15.4-210#2
// Tests: long arithmetic wraps silently
public class LongOverflow {
    public static void main(String[] args) {
        long max = 9223372036854775807L, min = -9223372036854775808L, x = 10000000000L;
        System.out.println(max + 1);
        System.out.println(min - 1);
        System.out.println(x * x);
        System.out.println(-min);
    }
}
