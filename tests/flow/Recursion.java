// JLS: 8.4.3.2-100, 14.17-410#3, 15.12.3-100
// Tests: Recursion 5000 deep and mutual recursion return correct values.
class Recursion {
    static long sum(int n) { if (n == 0) return 0; return n + sum(n - 1); }
    static boolean even(int n) { return n == 0 || odd(n - 1); }
    static boolean odd(int n) { return n != 0 && even(n - 1); }
    public static void main(String[] args) {
        System.out.println(sum(5000));
        System.out.println(even(5000));
        System.out.println(odd(5000));
    }
}
