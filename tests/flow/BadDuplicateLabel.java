// JLS: 14.7-210
// Tests: A label cannot be reused inside itself.
class BadDuplicateLabel {
    public static void main(String[] args) {
        a: { a: { } }
    }
}
