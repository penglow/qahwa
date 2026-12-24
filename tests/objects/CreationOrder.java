// The superclass constructor runs before the initializers of the subclass, which run in the order of the
// text (JLS 12.5).
class CreationOrder {
    static int say(String s, int v) { System.out.println(s); return v; }

    static class Base {
        int a = say("Base.a", 1);
        { say("Base block", 0); }
        Base(int n) { say("Base(int)", n); show(); }
        void show() { System.out.println("Base.show " + a); }
    }

    static class Derived extends Base {
        int b = say("Derived.b", 2);
        final int k = 9;
        final int late;
        { say("Derived block", 0); late = 5; }
        int c = say("Derived.c", 3);
        Derived() { this(say("argument of this", 7)); say("Derived()", 0); }
        Derived(int n) { super(say("argument of super", n)); say("Derived(int)", 0); }
        // Called from Base before the fields here have their values; k is a constant.
        void show() { System.out.println("Derived.show " + b + " " + c + " " + k + " " + late); }
    }

    public static void main(String[] args) {
        new Derived().show();
    }
}
