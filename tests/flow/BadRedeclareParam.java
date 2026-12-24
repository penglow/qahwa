// JLS: 6.4-200
// Tests: A method body cannot redeclare a parameter.
class BadRedeclareParam {
    static void f(int p) {
        int p = 1;
    }
    public static void main(String[] args) { f(0); }
}
