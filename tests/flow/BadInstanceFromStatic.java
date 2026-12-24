// JLS: 15.12.3-300-A-A
// Tests: A static method cannot call an instance method by simple name.
class BadInstanceFromStatic {
    void f() { }
    public static void main(String[] args) { f(); }
}
