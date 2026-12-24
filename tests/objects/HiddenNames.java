// A local hides a field, a field hides one of a class above, and a name is a variable before it is a type
// (JLS 6.4).
class HiddenNames {
    int x = 1;
    static String Other = "field";
    static class Other2 { static String length = "class"; }

    int sum(int x) { return x + this.x; }
    int shadow() { int y = x; { int x = 10; y += x; } y += x; return y; }

    static class Base { int v = 1; int get() { return v; } }
    static class Middle extends Base { long v = 2; }
    static class Low extends Middle {
        String v = "low";
        String all() { return v + super.v + ((Base) this).v + get(); }
    }

    public static void main(String[] args) {
        System.out.println(new HiddenNames().sum(5));
        System.out.println(new HiddenNames().shadow());
        System.out.println(new Low().all());
        System.out.println(Other.length());
        System.out.println(Other2.length);
    }
}
