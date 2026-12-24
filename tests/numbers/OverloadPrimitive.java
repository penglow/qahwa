// JLS: 5.1.2-200-A, 5.1.2-200-B, 5.1.2-200-C, 5.1.2-200-D
// Tests: the most specific widening overload is chosen
public class OverloadPrimitive {
    static void f(long x) { System.out.println("long"); }
    static void f(float x) { System.out.println("float"); }
    static void f(double x) { System.out.println("double"); }
    static void g(int x) { System.out.println("int"); }
    static void g(double x) { System.out.println("double"); }
    static void h(short x) { System.out.println("short"); }
    static void h(char x) { System.out.println("char"); }
    static void h(int x) { System.out.println("int"); }
    public static void main(String[] args) {
        byte b = 1;
        short s = 1;
        char c = 1;
        int i = 1;
        long l = 1;
        f(b); f(i); f(l); f(1f); f(1.0);
        g(b); g(c); g(l); g(1f);
        h(b); h(s); h(c); h(i); h(b + b); h(1);
    }
}
