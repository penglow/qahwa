// JLS: 5.6-200-D#2, 5.6-200-D#3, 15.19-430-B
// Tests: shift operands are promoted separately
public class ShiftPromotion {
    public static void main(String[] args) {
        byte b = -1;
        char c = 'a';
        System.out.println(b >>> 4);
        System.out.println((byte) (b >>> 4));
        System.out.println(c << 20);
        System.out.println(1 << 40L);
    }
}
