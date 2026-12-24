// JLS: 15.7-100, 15.7.1-100, 15.7.4-100#2
// Tests: operands evaluate left to right
public class EvaluationOrder {
    static int v(int n) { System.out.println(n); return n; }
    static void sum(int a, int b) { System.out.println(a * 10 + b); }
    public static void main(String[] args) {
        System.out.println(v(1) + v(2) * v(3));
        System.out.println(v(8) - v(2) - v(1));
        sum(v(4), v(5));
    }
}
