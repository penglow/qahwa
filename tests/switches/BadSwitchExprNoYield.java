// A switch rule block in a switch expression must yield or throw on every path.
class BadSwitchExprNoYield {
    static int value(int x) {
        return switch (x) {
            case 1 -> {
                System.out.println("one");
            }
            default -> 0;
        };
    }
}
