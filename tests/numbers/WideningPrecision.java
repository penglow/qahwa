// JLS: 5.1.2-300#1, 5.1.2-300#2, 5.1.2-500, 5.1.2-420
// Tests: widening to floating point rounds to nearest
public class WideningPrecision {
    public static void main(String[] args) {
        int i = 123456789;
        long l = 9007199254740993L;
        float f = i;
        double d = l;
        float g = l;
        System.out.println(f);
        System.out.println(d);
        System.out.println(g);
        System.out.println(i - (int) f);
    }
}
