// JLS: 6.3-520
// Tests: A local is not in scope before its declaration.
class BadUseBeforeDecl {
    public static void main(String[] args) {
        System.out.println(a);
        int a = 1;
    }
}
