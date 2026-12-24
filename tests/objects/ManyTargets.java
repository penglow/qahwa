// One call that reaches more methods than comparisons would be good for, in a deep and wide class tree.
class ManyTargets {
    static abstract class Op { abstract int run(int a, int b); int twice(int a, int b) { return run(run(a, b), b); } }
    static class Add extends Op { int run(int a, int b) { return a + b; } }
    static class Sub extends Op { int run(int a, int b) { return a - b; } }
    static class Mul extends Op { int run(int a, int b) { return a * b; } }
    static class And extends Op { int run(int a, int b) { return a & b; } }
    static class Or extends And { int run(int a, int b) { return a | b; } }
    static class Xor extends Or { int run(int a, int b) { return a ^ b; } }
    static class Nand extends Xor { int run(int a, int b) { return ~super.run(a, b); } }
    static class Same extends Nand { }
    static class Max extends Op { int run(int a, int b) { return a > b ? a : b; } int twice(int a, int b) { return a; } }

    public static void main(String[] args) {
        Op[] ops = { new Add(), new Sub(), new Mul(), new And(), new Or(), new Xor(), new Nand(), new Same(), new Max() };
        int x = 1234567;
        for (int i = 0; i < 45; i++) {
            Op op = ops[i % ops.length];
            x = op.run(x, i * 77 + 5);
            System.out.println(x + " " + op.twice(x, i));
        }
    }
}
