// JLS: 15.26.2-300-D
// Tests: compound assignment casts back to the left type
public class CompoundHiddenCast {
    public static void main(String[] args) {
        byte b = 10;
        short s = 10;
        int i = 10;
        long l = 10;
        b += 200;
        s *= 10000;
        i += 3.9;
        l -= 0.5;
        System.out.println(b);
        System.out.println(s);
        System.out.println(i);
        System.out.println(l);
        i *= 1e20;
        System.out.println(i);
        char c = 0;
        c -= 1;
        System.out.println((int) c);
        b = 1;
        b <<= 8;
        System.out.println(b);
        b = -1;
        b >>>= 4;
        System.out.println(b);
    }
}
