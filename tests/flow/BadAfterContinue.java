// JLS: 14.22-100, 14.22-300-B.3
// Tests: A statement after continue is unreachable.
class BadAfterContinue {
    public static void main(String[] args) {
        for (int i = 0; i < 1; i++) { continue; i++; }
    }
}
