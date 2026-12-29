// Integers of every size: negative values, limits, hex, octal and flags.
class FormatIntegers {
    public static void main(String[] args) {
        byte b = -1;
        short s = -300;
        int i = Integer.MIN_VALUE;
        long l = Long.MIN_VALUE;
        System.out.println(String.format("%d %d %d %d", b, s, i, l));
        System.out.println(String.format("%d %d %d %d", (byte) 127, (short) 32767, Integer.MAX_VALUE, Long.MAX_VALUE));
        System.out.println(String.format("%x %X %o", 255, -1, -1));
        System.out.println(String.format("%x %X %o", 0x7fffffffffffffffL, Long.MIN_VALUE, 0L));
        System.out.println(String.format("[%10d][%-10d][%010d][%,d]", 12345, 12345, -12345, -1234567));
        System.out.println(String.format("[%(d][%+d][% d][%+,d]", -42, 42, 42, 1234567));
        System.out.println(String.format("[%(,d][%+,d]", Long.MIN_VALUE, Long.MAX_VALUE));
        System.out.println(String.format("[%#x][%#X][%#o][%#08x]", 255, 255, 8, 255));
        System.out.println(String.format("%d %d %d %d", (byte) 0, (short) 0, 0, 0L));
        System.out.println(String.format("%d %d", 1 << 31, 1L << 63));
        System.out.println(String.format("[%5d][%-5d][%05d][% 05d]", 0, 0, 0, 7));
    }
}
