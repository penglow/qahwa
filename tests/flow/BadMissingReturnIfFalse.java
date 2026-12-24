// JLS: 8.4.7-240, 14.22-300-I
// Tests: if (true) return does not make the end unreachable.
class BadMissingReturnIfFalse {
    static int f(int n) { if (true) return n; }
    public static void main(String[] args) { f(1); }
}
