// JLS: 8.4.7-240, 14.22-300-R-B
// Tests: A loop with a reachable break can complete normally.
class BadMissingReturnLoopBreak {
    static int f(int n) { while (true) { if (n > 0) break; return 0; } }
    public static void main(String[] args) { f(1); }
}
