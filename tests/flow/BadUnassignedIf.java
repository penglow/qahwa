// JLS: 16.2.7-100-A
// Tests: Assignment in an if without else is not definite.
class BadUnassignedIf {
    public static void main(String[] args) {
        int a;
        if (args.length == 0) a = 1;
        System.out.println(a);
    }
}
