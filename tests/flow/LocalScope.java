// JLS: 6.3-520, 6.3-530, 6.4-210
// Tests: Sibling blocks and loops may reuse a local name after its scope ends.
class LocalScope {
    public static void main(String[] args) {
        { int a = 1; System.out.println(a); }
        { int a = 2; System.out.println(a); }
        for (int i = 0; i < 2; i++) System.out.println(i);
        for (int i = 5; i < 7; i++) System.out.println(i);
        int i = 9;
        System.out.println(i);
    }
}
