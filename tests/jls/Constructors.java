/** JLS 8.8.7.1, 12.5.220: constructor invocation order and abrupt completion. */
class Constructors {
    static class Outer {
        class Sup {
            Sup() { System.out.println("Sup"); }
        }
        class Sub extends Sup {
            Sub(Outer o) { o.super(); }
            Sub() { getOuter().super(); }
        }
    }

    static Outer getOuter() { throw new IllegalArgumentException("qualifier"); }

    static class Parent {
        Parent() { System.out.println("Parent"); }
    }

    static class Prologue extends Parent {
        Prologue() {
            if (true) throw new IllegalStateException("prologue");
            super();
        }
    }

    static class ThisChain {
        ThisChain() { this(0); }
        ThisChain(int x) { throw new IllegalStateException("this chain"); }
    }

    static class BadSuper {
        BadSuper() { throw new IllegalArgumentException("super"); }
    }

    static class ExplicitSuper extends BadSuper {
        ExplicitSuper() { super(); }
    }

    static class ImplicitSuper extends BadSuper {
    }

    static int init(String label) {
        System.out.println(label);
        return 1;
    }

    static class InitOrder {
        int a = init("field a");
        {
            System.out.println("block");
            if (true) throw new IllegalStateException("initializer");
        }
        int b = init("field b");
        InitOrder() { System.out.println("ctor"); }
    }

    static class BodyThrows {
        BodyThrows() {
            System.out.println("body before");
            if (true) throw new IllegalStateException("body");
        }
    }

    // jls: 8.8.7.1-530-A#2
    static void qualifiedSuperNull() {
        Outer outer = new Outer();
        try { outer.new Sub(null); } catch (NullPointerException e) { System.out.println("null qualifier " + e.getClass().getSimpleName()); }
    }

    // jls: 8.8.7.1-530-A#3
    static void qualifiedSuperAbrupt() {
        Outer outer = new Outer();
        try { outer.new Sub(); } catch (IllegalArgumentException e) { System.out.println("abrupt qualifier " + e.getMessage()); }
    }

    // jls: 12.5-220-C#2
    static void prologueAbrupt() {
        try { new Prologue(); } catch (IllegalStateException e) { System.out.println("prologue " + e.getMessage()); }
    }

    // jls: 12.5-220-D#3
    static void explicitInvocationAbrupt() {
        try { new ThisChain(); } catch (IllegalStateException e) { System.out.println("this " + e.getMessage()); }
        try { new ExplicitSuper(); } catch (IllegalArgumentException e) { System.out.println("super " + e.getMessage()); }
    }

    // jls: 12.5-220-E#3
    static void implicitSuperAbrupt() {
        try { new ImplicitSuper(); } catch (IllegalArgumentException e) { System.out.println("implicit " + e.getMessage()); }
    }

    // jls: 12.5-220-F#2
    static void initializerAbrupt() {
        try { new InitOrder(); } catch (IllegalStateException e) { System.out.println("initializer " + e.getMessage()); }
    }

    // jls: 12.5-220-G#2
    static void constructorBodyAbrupt() {
        BodyThrows b = null;
        try { b = new BodyThrows(); } catch (IllegalStateException e) { System.out.println("body " + e.getMessage() + " null=" + (b == null)); }
    }

    public static void main(String[] args) {
        qualifiedSuperNull();
        qualifiedSuperAbrupt();
        prologueAbrupt();
        explicitInvocationAbrupt();
        implicitSuperAbrupt();
        initializerAbrupt();
        constructorBodyAbrupt();
    }
}
