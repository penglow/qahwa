// JLS: 15.28.1-130
// Tests: A switch expression on int needs a default.
class BadSwitchExprNotExhaustive {
    public static void main(String[] args) {
        int v = switch (args.length) { case 0 -> 1; };
    }
}
