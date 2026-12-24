// JLS: 4.2.2-220, 15.18.2-400#1, 15.18.2-400#2, 15.17.1-200#1, 15.15.4-210#3
// Tests: int arithmetic wraps silently
public class IntOverflow {
    public static void main(String[] args) {
        int max = 2147483647, min = -2147483648, x = 100000;
        System.out.println(max + 1);
        System.out.println(min - 1);
        System.out.println(x * x);
        System.out.println(-min);
    }
}
