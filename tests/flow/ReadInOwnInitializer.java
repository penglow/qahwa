// A variable counts as assigned in code that a constant condition makes unreachable (JLS 16.1.5), even
// before its own initializer has ended.
class ReadInOwnInitializer {
    static long zero = 0;

    public static void main(String[] args) {
        int d = true ? 1 : switch (1) { default -> d; };
        long e = false ? e + 1 : zero;
        double f = true || f > 0 ? 2.5 : 3;
        System.out.println(d);
        System.out.println(e);
        System.out.println(f);
    }
}
