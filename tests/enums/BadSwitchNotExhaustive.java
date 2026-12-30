// JLS 15.28.1: a switch expression must cover every enum constant.
class BadSwitchNotExhaustive {
    enum Color { RED, GREEN, BLUE }
    static int code(Color c) {
        return switch (c) {
            case RED -> 1;
            case GREEN -> 2;
        };
    }
    public static void main(String[] args) {
        System.out.println(code(Color.BLUE));
    }
}
