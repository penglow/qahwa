// JLS: 14.22-300-L
// Tests: A switch with default whose groups all return cannot complete normally.
class BadAfterSwitchReturns {
    public static void main(String[] args) {
        switch (args.length) { case 0: return; default: return; }
        System.out.println(1);
    }
}
