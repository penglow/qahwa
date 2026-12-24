// JLS: 15.12.2.2-220
// Tests: An int constant is not narrowed to byte in a method call.
class BadNoApplicable {
    static void f(byte b) { }
    public static void main(String[] args) { f(1); }
}
