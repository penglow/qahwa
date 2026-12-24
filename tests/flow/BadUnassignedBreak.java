// JLS: 16.2.10-100-A
// Tests: A break before the assignment leaves the local unassigned after the loop.
class BadUnassignedBreak {
    public static void main(String[] args) {
        int a;
        while (true) { if (args.length == 0) break; a = 1; break; }
        System.out.println(a);
    }
}
