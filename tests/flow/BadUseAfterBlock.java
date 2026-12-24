// JLS: 6.3-520
// Tests: A local is not in scope after its block ends.
class BadUseAfterBlock {
    public static void main(String[] args) {
        { int a = 1; }
        System.out.println(a);
    }
}
