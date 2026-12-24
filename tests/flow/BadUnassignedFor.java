// JLS: 16.2.12-100-A
// Tests: Assignment only in a for body is not definite.
class BadUnassignedFor {
    public static void main(String[] args) {
        int a;
        for (int i = 0; i < 1; i++) a = i;
        System.out.println(a);
    }
}
