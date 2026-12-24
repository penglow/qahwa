// JLS: 16-200
// Tests: A blank final assigned in an if cannot be assigned again.
class BadFinalMaybeTwice {
    public static void main(String[] args) {
        final int a;
        if (args.length == 0) a = 1;
        a = 2;
    }
}
