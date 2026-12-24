// JLS: 8.4.7-240, 14.22-300-L-D
// Tests: A switch statement without default can complete normally.
class BadMissingReturnSwitch {
    static int f(int n) { switch (n) { case 1: return 1; case 2: return 2; } }
    public static void main(String[] args) { f(1); }
}
