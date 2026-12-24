// JLS: 16-100
// Tests: A compound assignment needs an assigned variable.
class BadCompoundUnassigned {
    public static void main(String[] args) {
        int a;
        a += 1;
    }
}
