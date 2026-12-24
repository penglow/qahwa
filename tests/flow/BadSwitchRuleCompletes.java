// JLS: 15.28.1-110
// Tests: A rule block in a switch expression cannot complete normally.
class BadSwitchRuleCompletes {
    public static void main(String[] args) {
        int v = switch (args.length) { case 0 -> { } default -> 1; };
    }
}
