// JLS: 14.17-310
// Tests: return cannot leave a switch expression.
class BadReturnInSwitchExpr {
    static int f(int n) {
        int v = switch (n) { case 0 -> 2; default -> { return 1; } };
        return v;
    }
    public static void main(String[] args) { f(1); }
}
