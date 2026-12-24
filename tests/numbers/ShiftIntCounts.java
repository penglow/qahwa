// JLS: 15.19-410, 15.19-420#1, 15.19-430, 15.19-430-B
// Tests: int shift count uses the low five bits
public class ShiftIntCounts {
    public static void main(String[] args) {
        int one = 1, n = -8;
        System.out.println(one << 32);
        System.out.println(one << 33);
        System.out.println(one << -1);
        System.out.println(one << 31);
        System.out.println(n >> 1);
        System.out.println(n >>> 1);
        System.out.println(n >>> 32);
        System.out.println(n >> -31);
        System.out.println(one << 4294967297L);
    }
}
