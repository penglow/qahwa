// JLS: 16.1.5-200-A
// Tests: Assignment in one arm of ?: is not definite.
class BadUnassignedConditional {
    public static void main(String[] args) {
        int a;
        int b = args.length > 0 ? (a = 1) : 2;
        System.out.println(a);
    }
}
