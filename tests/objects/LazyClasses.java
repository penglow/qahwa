// When each class is initialized (JLS 12.4.1).
class LazyClasses {
    static int say(String s, int v) { System.out.println(s); return v; }
    static class Parent { static int p = say("Parent", 1); static final int CONSTANT = 5; static void m() { } }
    static class Child extends Parent { static int c = say("Child", 2); }
    static class Other { static int o = say("Other", 3); int f; }
    interface Quiet { int Q = say("Quiet", 4); }
    interface Loud { int L = say("Loud", 5); default void d() { } }
    static class Impl implements Quiet, Loud { static int i = say("Impl", 6); }

    public static void main(String[] args) {
        System.out.println(Child.CONSTANT);
        System.out.println(Child.p);
        Other[] none = new Other[3];
        Other nothing = null;
        System.out.println(none.length);
        System.out.println(nothing instanceof Other);
        new Child();
        Child.m();
        new Impl();
        System.out.println(Impl.Q);
        for (int i = 0; i < 0; i++) System.out.println(Other.o);
        new Other().f = say("value", 7);
    }
}
