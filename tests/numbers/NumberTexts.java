// The texts of numbers of every size, compared through their hash codes.
public class NumberTexts {
    static long s = 88172645463325252L;
    static long r() { s ^= s << 13; s ^= s >>> 7; s ^= s << 17; return s; }
    public static void main(String[] a) {
        long h = 0;
        for (int e = 0; e < 2048; e++) {
            long part = 0;
            for (int i = 0; i < 50; i++) {
                long m = i == 0 ? 0 : i == 1 ? 1 : i == 2 ? 0xFFFFFFFFFFFFFL : i < 40 ? i : r() >>> 12;
                part = part * 31 + Double.toString(Double.longBitsToDouble((long) (e | (i & 1) << 11) << 52 | m)).hashCode();
            }
            h = h * 31 + part;
            if (e % 128 == 0 || e == 2047) System.out.println(e + " " + h);
        }
        for (int i = 0; i < 30000; i++) h = h * 31 + Float.toString(Float.intBitsToFloat((int) r())).hashCode();
        System.out.println(h);
        for (int i = 0; i < 30000; i++) { long x = r() >> (i & 63); h = h * 31 + Long.toString(x).hashCode(); h = h * 31 + Integer.toString((int) x).hashCode(); }
        System.out.println(h);
        for (int i = 0; i < 30000; i++) h = h * 31 + Double.toString((r() >> 44) / (double) new int[] {1, 10, 100, 1000, 8, 3}[i % 6]).hashCode();
        System.out.println(h);
        long p = 1;
        for (int i = 0; i < 19; i++, p *= 10) System.out.println(p + " " + -p + " " + (p - 1) + " " + (double) p + " " + 1 / (double) p + " " + (float) p + " " + (int) p);
        System.out.println(Long.MIN_VALUE + " " + Long.MAX_VALUE + " " + Integer.MIN_VALUE + " " + Integer.MAX_VALUE + " " + Double.MIN_VALUE + " " + Double.MAX_VALUE + " " + Float.MIN_VALUE + " " + Float.MAX_VALUE + " " + Double.MIN_NORMAL + " " + -0.0 + " " + 0f);
    }
}
