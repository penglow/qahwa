// JLS: 16.1.3-100-A
// Tests: The right side of || may not run.
class BadUnassignedOr {
    public static void main(String[] args) {
        int a;
        if (args.length == 0 || (a = 1) > 0) System.out.println(a);
    }
}
