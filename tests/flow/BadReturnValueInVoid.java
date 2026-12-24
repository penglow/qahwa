// JLS: 14.17-330
// Tests: A void method cannot return a value.
class BadReturnValueInVoid {
    static void f(int n) { return n; }
    public static void main(String[] args) { f(1); }
}
