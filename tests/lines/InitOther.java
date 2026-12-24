// Tests: the trace of a failing initializer
class InitOther {
    public static void main(String[] args) { System.out.println("m"); B.f(); }
}
class B {
    static int zero = 0;
    static int x = 1 /
        zero;
    static void f() { }
}
