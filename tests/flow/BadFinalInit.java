// JLS: 16-200
// Tests: A final local with an initializer cannot be reassigned.
class BadFinalInit {
    public static void main(String[] args) {
        final int a = 1;
        a++;
    }
}
