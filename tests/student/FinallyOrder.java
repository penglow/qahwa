// Uses: exceptions, finally, return override, multi-catch
public class FinallyOrder {
    static int count = 0;
    static int f(int x) {
        try {
            if (x == 0) return 1 / x;
            if (x == 1) return Integer.parseInt("nope");
            if (x == 2) { int[] a = new int[2]; return a[x]; }
            return x * 10;
        } catch (ArithmeticException | NumberFormatException e) {
            System.out.println(e.getClass().getSimpleName() + ": " + e.getMessage());
            return -1;
        } finally {
            count++;
            System.out.println("finally " + x);
        }
    }
    @SuppressWarnings("finally")
    static int g() {
        try { throw new RuntimeException("lost"); }
        finally { return 5; }
    }
    public static void main(String[] args) {
        for (int i = 0; i < 4; i++) {
            try {
                System.out.println("result " + f(i));
            } catch (ArrayIndexOutOfBoundsException e) {
                System.out.println(e.getMessage());
            }
        }
        System.out.println(g() + " " + count);
    }
}
