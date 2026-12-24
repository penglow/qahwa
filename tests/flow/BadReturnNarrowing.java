// JLS: 14.17-340
// Tests: A long value cannot be returned as int.
class BadReturnNarrowing {
    static int f(long n) { return n; }
    public static void main(String[] args) { f(1); }
}
