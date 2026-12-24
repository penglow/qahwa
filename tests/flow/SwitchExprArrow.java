// JLS: 15.28.2-200-C-A#1, 15.28.2-200-C-B#1, 15.28.2-300-B
// Tests: A switch expression yields from expressions and blocks.
class SwitchExprArrow {
    static int f(int n) {
        return switch (n) {
            case 0 -> 5;
            case 1, 2 -> { int t = n * 10; yield t; }
            default -> -n;
        };
    }
    public static void main(String[] args) { for (int i = 0; i < 4; i++) System.out.println(f(i)); }
}
