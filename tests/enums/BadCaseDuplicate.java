// JLS 14.11.1: two case constants cannot have the same value.
class BadCaseDuplicate {
    enum Color { RED, GREEN, BLUE }
    static int code(Color c) {
        return switch (c) {
            case RED -> 1;
            case GREEN -> 2;
            case RED -> 3;
            default -> 0;
        };
    }
    public static void main(String[] args) {
        System.out.println(code(Color.GREEN));
    }
}
