// JLS: 15.7.2-110, 15.17.2-210#3
// Tests: both operands run before division throws
public class DivisorEvaluatedBeforeThrow {
    static int v(int n) { System.out.println(n); return n; }
    public static void main(String[] args) {
        System.out.println(v(1) / v(0) + v(2));
    }
}
