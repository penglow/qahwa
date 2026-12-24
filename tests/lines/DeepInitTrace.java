class DeepInitTrace {
    static {
        f(3000);
    }

    static int f(int n) {
        return n == 0 ? 1 / n : f(n - 1) + 1;
    }

    public static void main(String[] a) {
    }
}
