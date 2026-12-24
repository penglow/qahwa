// JLS: 15.12.2.5-530#1
// Tests: Two overloads with neither more specific are ambiguous.
class BadAmbiguousOverload {
    static void f(int a, long b) { }
    static void f(long a, int b) { }
    public static void main(String[] args) { f(1, 2); }
}
