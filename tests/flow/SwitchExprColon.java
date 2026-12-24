// JLS: 15.28.2-200-C-D#1, 14.21-400#3
// Tests: A colon-form switch expression falls through to a yield.
class SwitchExprColon {
    public static void main(String[] args) {
        for (int i = 0; i < 4; i++) {
            int a = 0;
            int v = switch (i) {
                case 0: a += 1;
                case 1: a += 2; yield a;
                case 2: yield 7;
                default: yield a - 1;
            };
            System.out.println(v);
        }
    }
}
