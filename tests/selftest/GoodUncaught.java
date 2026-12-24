// JLS: none
// Tests: the test tool itself, case GoodUncaught
class GoodUncaught {
    public static void main(String[] args) {
        System.out.println(1 / (args.length * 0));
    }
}
