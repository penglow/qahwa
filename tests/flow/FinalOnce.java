// JLS: 16-200
// Tests: A blank final may be assigned once on each branch.
class FinalOnce {
    public static void main(String[] args) {
        final int a;
        if (args.length == 0) a = 1; else a = 2;
        System.out.println(a);
    }
}
