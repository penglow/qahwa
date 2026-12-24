// JLS: 6.4-210
// Tests: An inner block cannot redeclare an enclosing local.
class BadShadowInBlock {
    public static void main(String[] args) {
        int a = 1;
        { int a = 2; System.out.println(a); }
    }
}
