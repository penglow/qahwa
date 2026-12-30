public class BadAssertValueVoid {
    void f() { }
    void m() {
        assert true : f();
    }
}
