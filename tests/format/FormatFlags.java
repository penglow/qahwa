// The flags -, #, +, space, 0, , and (, plus widths and precisions.
class FormatFlags {
    public static void main(String[] args) {
        System.out.println(String.format("[%+d][% d][%,d][%(d][%08d][%-8d]", 1234, 1234, 1234567, -1234, -42, 42) + "|");
        System.out.println(String.format("[%+,d][%-(,15d][%,012d][%#x][%#X][%#o][%#08x]", 1234567, -1234, 1234, 255, 255, 8, 255));
        System.out.println(String.format("[%#.0f][%#e][%+f][% f][%(f][%012.3f][%-12.3f]|", 1.0, 1.0, 2.5, 2.5, -2.5, 3.14159, 2.0));
        System.out.println(String.format("[%+,.2f][%,.2f][%(,.2f][%020.2f]", 1234.5, 1234.5, -1234.5, -1234.5));
        System.out.println(String.format("[%10.2f][%-10.2f][%010.2f][%.0f][%.5f]", 3.14159, 3.14159, 3.14159, 2.5, 9.995));
        System.out.println(String.format("[%10s][%-10s][%.3s][%10.3s]", "format", "format", "format", "format"));
        System.out.println(String.format("[%5d][%-5d][%05d][%+05d][%(05d]", 12, 12, -12, 12, -12));
        System.out.println(String.format("[%06x][%-6X][%#6o][% 6d]", 255, 255, 8, 42));
        System.out.println(String.format("[%#x][%#o][%#x][%#o]", 0, 0, 15, 15));
        System.out.println(String.format("%-(,12d|", -9876543));
        System.out.println(String.format("[%+.1f][% .1f][%+.1e][% .1e]", 3.5, 3.5, 3.5, 3.5));
        System.out.println(String.format("[%012x][%-12x][%012o]", 255, 255, 255));
        System.out.println(String.format("[%8.3s][%-8.3s][%08.2f]", "abcdef", "abcdef", 1.5));
        System.out.println(String.format("[%(,012d][%+,08d]", -1234, 1234));
        System.out.println(String.format("[% 05.1f][%+06.1f]", 2.5, 2.5));
        System.out.println(String.format("[%#.3e][%#.3f]", 1.0, 2.0));
        System.out.println(String.format("[%08e][%-14E]", -1.5, 1.5));
        System.out.println(String.format("[%,d][%(,d][%+d][% d]", 0, 0, 0, 0));
        System.out.println(String.format("[%#o][%#X]", 0, 0));
        System.out.println(String.format("[%10.4f][%-10.4f]", 12.34567, 12.34567));
    }
}
