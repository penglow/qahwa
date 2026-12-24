// JLS: 15.19-400, 15.19-430-C
// Tests: long shift count uses the low six bits
public class ShiftLongCounts {
    public static void main(String[] args) {
        long one = 1, n = -8;
        System.out.println(one << 64);
        System.out.println(one << 65);
        System.out.println(one << -1);
        System.out.println(n >> 1);
        System.out.println(n >>> 1);
        System.out.println(n >>> -1);
    }
}
