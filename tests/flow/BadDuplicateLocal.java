// JLS: 6.4-210
// Tests: A local cannot be declared twice in one block.
class BadDuplicateLocal {
    public static void main(String[] args) {
        int a = 1;
        int a = 2;
        System.out.println(a);
    }
}
