// JLS: 14.17-320
// Tests: A value method cannot use a bare return.
class BadBareReturn {
    static int f(int n) { return; }
    public static void main(String[] args) { f(1); }
}
