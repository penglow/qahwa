// JLS: 8.4.7-240
// Tests: An if without else can complete normally.
class BadMissingReturnIf {
    static int f(int n) { if (n > 0) return 1; }
    public static void main(String[] args) { f(1); }
}
