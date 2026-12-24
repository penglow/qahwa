// JLS: 5.1.3-300#1, 5.1.3-300#2, 5.1.3-310#1, 5.1.3-310#2
// Tests: integral narrowing keeps the low bits
public class NarrowIntegral {
    public static void main(String[] args) {
        int i = 0x12348765;
        long l = 0x123456789abcdefL;
        System.out.println((byte) i);
        System.out.println((short) i);
        System.out.println((int) (char) i);
        System.out.println((int) l);
        System.out.println((byte) 128);
        System.out.println((short) 65535);
        System.out.println((int) (char) -1);
    }
}
