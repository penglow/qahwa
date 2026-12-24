// JLS: 15.28.1-120
// Tests: A colon-form switch expression cannot run off its end.
class BadSwitchExprNoResult {
    public static void main(String[] args) {
        int v = switch (args.length) { case 0: yield 1; default: System.out.println(0); };
    }
}
