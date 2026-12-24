class Overflow {
    static int depth;
    static int down(int n) { depth++; return down(n + 1) + 1; }

    public static void main(String[] args) {
        try {
            down(0);
        } catch (StackOverflowError e) {
            System.out.println("caught " + e.getMessage() + " " + (depth > 5000));
        }
        boolean on = false;
        assert on = true;
        System.out.println("assertions " + on);
        System.out.println(sum(9000));
    }

    static long sum(int n) { return n == 0 ? 0 : n + sum(n - 1); }
}
