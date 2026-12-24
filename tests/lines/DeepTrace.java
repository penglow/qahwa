class DeepTrace {
    static int f(int n) {
        return n == 0 ? 1 / n : f(n - 1) + 1;
    }

    public static void main(String[] a) {
        f(3000);
    }
}
