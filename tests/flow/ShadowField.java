// JLS: 6.3-310#1, 6.4.1-310, 6.4.1-320
// Tests: A local or parameter shadows a static field, which stays reachable by class name.
class ShadowField {
    static int x = 10;
    static void f(int x) { System.out.println(x); System.out.println(ShadowField.x); }
    public static void main(String[] args) {
        System.out.println(x);
        int x = 1;
        System.out.println(x);
        f(2);
        System.out.println(ShadowField.x);
    }
}
