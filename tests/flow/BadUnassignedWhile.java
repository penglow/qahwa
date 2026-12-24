// JLS: 16.2.10-100-A
// Tests: Assignment only in a while body is not definite.
class BadUnassignedWhile {
    public static void main(String[] args) {
        int a;
        while (args.length > 0) { a = 1; break; }
        System.out.println(a);
    }
}
