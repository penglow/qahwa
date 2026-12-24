// Uses: inheritance, field hiding, overloading, dynamic dispatch
public class FieldHiding {
    static class A {
        String name = "A";
        static String kind() { return "kA"; }
        String who() { return "A:" + name; }
    }
    static class B extends A {
        String name = "B";
        static String kind() { return "kB"; }
        @Override
        String who() { return "B:" + name + "/" + super.name; }
    }
    static void show(A a) { System.out.println("show(A) " + a.who()); }
    static void show(B b) { System.out.println("show(B) " + b.who()); }
    static void num(long x) { System.out.println("long " + x); }
    static void num(Integer x) { System.out.println("Integer " + x); }
    static void num(int... x) { System.out.println("varargs " + x.length); }
    public static void main(String[] args) {
        A ab = new B();
        System.out.println(ab.name + " " + ((B) ab).name);
        show(ab);
        show((B) ab);
        System.out.println(ab.kind() + " " + B.kind());
        num(5);
        num(Integer.valueOf(5));
        num(1, 2);
        num();
        try {
            A plain = new A();
            B bad = (B) plain;
            System.out.println(bad.who());
        } catch (ClassCastException e) {
            System.out.println("cast failed");
        }
    }
}
