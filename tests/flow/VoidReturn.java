// JLS: 14.17-400, 14.8-200
// Tests: A bare return leaves a void method early and a call statement discards a value.
class VoidReturn {
    static int count;
    static int bump() { return ++count; }
    static void f(int n) { if (n < 0) return; System.out.println(n); }
    public static void main(String[] args) {
        bump();
        bump();
        f(-1);
        f(count);
    }
}
