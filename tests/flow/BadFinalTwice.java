// JLS: 16-200
// Tests: A final local cannot be assigned twice.
class BadFinalTwice {
    public static void main(String[] args) {
        final int a;
        a = 1;
        a = 2;
    }
}
