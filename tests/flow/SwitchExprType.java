// JLS: 15.28.1-410-C
// Tests: A standalone switch expression with int and double results is double.
class SwitchExprType {
    public static void main(String[] args) {
        System.out.println(switch (args.length) { case 0 -> 1; default -> 2.5; });
    }
}
