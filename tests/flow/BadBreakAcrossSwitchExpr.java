// JLS: 14.15-410#1
// Tests: break cannot jump out of a switch expression.
class BadBreakAcrossSwitchExpr {
    public static void main(String[] args) {
        while (true) {
            int v = switch (args.length) {
                case 0 -> { break; }
                default -> 1;
            };
        }
    }
}
