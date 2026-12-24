// JLS: 14.17-410#2, 15.17.2-210#3
// Tests: An uncaught ArithmeticException in a nested call ends the program after earlier output.
class UncaughtDivide {
    static int inner(int d) { return 10 / d; }
    static int outer(int d) { return inner(d) + 1; }
    public static void main(String[] args) {
        System.out.println(outer(5));
        System.out.println(outer(0));
        System.out.println(99);
    }
}
