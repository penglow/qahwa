// JLS: 16-100
// Tests: A local read without any assignment is rejected.
class BadUnassigned {
    public static void main(String[] args) {
        int a;
        System.out.println(a);
    }
}
