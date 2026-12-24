// JLS: 4.2.2-210#2, 4.2.2-210#1, 5.6-200-C, 5.6-500#2
// Tests: byte, short and char add as int
public class PromoteByteShortChar {
    public static void main(String[] args) {
        byte a = 100, b = 100;
        short s = 30000;
        char c = 'A';
        System.out.println(a + b);
        System.out.println(s + s);
        System.out.println(c + 1);
        System.out.println(c + c);
        System.out.println((char) (c + 1));
        System.out.println(a * b * s);
    }
}
