// Division by a power of two rounds towards zero, and the rest has the sign of the left side
// (JLS 15.17.2, 15.17.3). A compiler may use shifts, which round down.
class DivideByPowerOfTwo {
    static void ints(int n) {
        System.out.println(n / 2);
        System.out.println(n % 2);
        System.out.println(n / 8);
        System.out.println(n % 8);
        System.out.println(n / 1073741824);
        System.out.println(n % 1073741824);
        System.out.println(n / -2147483648);
        System.out.println(n % -2147483648);
        System.out.println(n / 1);
        System.out.println(n % 1);
        System.out.println(n % 2 == 0);
        System.out.println(n % 2 != 0);
        System.out.println(n % 2 == 1);
        System.out.println(n % 16 == 0 ? 5 : 6);
        if (n % 4 == 0) System.out.println(4);
        if (n % 4 != 0) System.out.println(-4);
        System.out.println(0 == n % 4);
    }

    static void longs(long n) {
        System.out.println(n / 2);
        System.out.println(n % 2);
        System.out.println(n / 4294967296L);
        System.out.println(n % 4294967296L);
        System.out.println(n / 4611686018427387904L);
        System.out.println(n % 4611686018427387904L);
        System.out.println(n / -9223372036854775808L);
        System.out.println(n % -9223372036854775808L);
        System.out.println(n % 4294967296L == 0);
        System.out.println(n % 2 != 0);
    }

    public static void main(String[] args) {
        for (int i = -17; i <= 17; i++) ints(i);
        ints(2147483647);
        ints(-2147483647);
        ints(-2147483648);
        ints(1073741824);
        ints(-1073741825);
        for (int i = -5; i <= 5; i++) longs(i);
        for (int k = 30; k < 64; k++) {
            longs((1L << k) - 1);
            longs(1L << k);
            longs(-(1L << k) - 1);
        }
    }
}
