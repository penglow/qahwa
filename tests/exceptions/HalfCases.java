public class HalfCases {
    static int f(int n, long p) {
        try { return f(n + 1, p + n); }
        catch (StackOverflowError e) { return Character.toUpperCase('\u0436'); }
    }
    public static void main(String[] a) {
        System.out.println(f(0, 1));
        System.out.println((int) Character.toUpperCase('\u0436'));
    }
}
