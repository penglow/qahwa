// JLS: 16-200
// Tests: A blank final cannot be assigned inside a loop.
class BadFinalInLoop {
    public static void main(String[] args) {
        final int a;
        for (int i = 0; i < 2; i++) a = i;
    }
}
