// JLS: 5.2-100, 15.29-110-M
// Tests: int constants narrow implicitly when they fit
public class ConstantNarrowing {
    public static void main(String[] args) {
        final int k = 60;
        byte a = k + 67;
        short s = 'a' * 2;
        char c = 65;
        byte d = -128;
        char e = (short) 7;
        final char f = 'z';
        byte g = f;
        System.out.println(a);
        System.out.println(s);
        System.out.println(c);
        System.out.println(d);
        System.out.println((int) e);
        System.out.println(g);
    }
}
