// JLS: 15.12.2.2-220, 15.12.2.5-100#2
// Tests: The most specific primitive overload wins, by widening.
class PrimitiveOverloads {
    static void f(int x) { System.out.println(1); }
    static void f(long x) { System.out.println(2); }
    static void f(double x) { System.out.println(3); }
    static void g(long x) { System.out.println(4); }
    static void g(float x) { System.out.println(5); }
    static void h(short x) { System.out.println(6); }
    static void h(int x) { System.out.println(7); }
    public static void main(String[] args) {
        byte b = 1; short s = 1; char c = 'a';
        f(b); f(s); f(c); f(1); f(1L); f(1.0f);
        g(1); g(1L); g(1.0f);
        h(b); h(s); h(c); h(1);
    }
}
