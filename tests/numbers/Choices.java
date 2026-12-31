// `? :` between variables: the order of evaluation, conditions that change a variable or fail, and every kind of number.
public class Choices {
    static int calls;
    static int field = 7;

    static int next() {
        field += 10;
        return ++calls;
    }
    static int of(int a, int b) {
        return a > b ? a : b;
    }
    static double of(double a, double b) {
        return a < b ? a : b;
    }
    static long wide(int a, long b) {
        return a < b ? a : b;
    }
    static double mixed(int a, double b, char c) {
        return a == c ? a : b;
    }
    static boolean flag(boolean a, boolean b, int x) {
        return x != 0 ? a : b;
    }

    public static void main(String[] args) {
        int a = 3, b = 5;
        System.out.println((a > (b = 1) ? a : b) + " " + b);
        System.out.println((a < (a = 9) ? a : b) + " " + a);
        System.out.println((a++ > 9 ? a : b) + " " + a);
        System.out.println((next() == 1 ? a : field) + " " + field);
        System.out.println((next() == 1 ? a : field) + " " + field);
        int zero = 0;
        try {
            System.out.println(a / zero > b ? a : b);
        } catch (ArithmeticException e) {
            System.out.println(e.getMessage() + " " + e.getStackTrace()[0].getLineNumber());
        }
        Integer none = null, five = 5;
        try {
            System.out.println(none > b ? a : b);
        } catch (NullPointerException e) {
            System.out.println(e.getMessage() + " " + e.getStackTrace()[0].getLineNumber());
        }
        System.out.println(five > b ? a : b);
        System.out.println(true ? none : five);
        int[] list = {-2147483648, -1, 0, 1, 2147483647};
        for (int x : list) for (int y : list) System.out.print(of(x, y) + " " + wide(x, y) + " " + Math.max(x, y) + " " + Math.min(x, y) + ";");
        System.out.println();
        double[] reals = {-0.0, 0.0, 1.5, Double.NaN, Double.NEGATIVE_INFINITY};
        for (double x : reals) for (double y : reals) System.out.print(of(x, y) + " ");
        System.out.println();
        System.out.println(mixed(65, 2.5, 'A') + " " + mixed(66, 2.5, 'A') + " " + flag(true, false, 1) + " " + flag(true, false, 0));
        byte small = 1;
        char c = 'x';
        short s = -3;
        System.out.println((a > b ? c : 'y') + " " + (a > b ? small : s) + " " + (a > b ? c : a) + " " + (a > b ? 1L : a));
        Object o = a > b ? a : 2.0;
        System.out.println(o);
        int best = 0;
        for (int i = 0; i < 100; i++) {
            int v = i * 37 % 91;
            best = v > best ? v : best;
            if (v == best ? flag(true, i > 50, v) : v < 0) calls++;
        }
        System.out.println(best + " " + calls);
    }
}
