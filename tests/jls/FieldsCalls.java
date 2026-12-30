/** JLS 15.11.1, 15.12.4, 15.9.4, 12.3.3: field access, method invocation and creation. */
class FieldsCalls {
    static class Holder {
        static int sx = 5;
        int x = 7;
    }

    static class Target {
        int call(int a, int b, int c) {
            System.out.print("called ");
            return a + b + c;
        }
    }

    static class Outer {
        class Inner {
            Inner(int a) { System.out.println("Inner " + a); }
            Inner(int a, int b, int c) { System.out.println("Inner3 " + (a + b + c)); }
        }
    }

    interface Job { void run(); }

    static int side(String label, int value) {
        System.out.print(label + " ");
        return value;
    }

    static int argBoom() {
        System.out.print("b ");
        throw new IllegalStateException("arg");
    }

    static Holder getHolder() { throw new IllegalStateException("primary"); }

    static Target getTarget() { throw new IllegalStateException("target"); }

    static Outer getOuter() { throw new IllegalStateException("qualifier"); }

    native static int missing();

    // jls: 15.11.1-200-A-A#2
    static void staticFieldPrimaryAbrupt() {
        try {
            int v = getHolder().sx;
            System.out.println(v);
        } catch (IllegalStateException e) {
            System.out.println("static field " + e.getMessage());
        }
    }

    // jls: 15.11.1-200-B-A#2
    static void instanceFieldPrimaryAbrupt() {
        try {
            int v = getHolder().x;
            System.out.println(v);
        } catch (IllegalStateException e) {
            System.out.println("instance field " + e.getMessage());
        }
    }

    // jls: 15.11.1-200-B-B
    static void instanceFieldNullPrimary() {
        Holder h = null;
        try {
            int v = h.x;
            System.out.println(v);
        } catch (NullPointerException e) {
            System.out.println("null primary " + e.getClass().getSimpleName());
        }
    }

    // jls: 15.12.4.1-100-D.1
    static void invocationPrimaryAbrupt() {
        try {
            int v = getTarget().call(side("arg", 1), 2, 3);
            System.out.println(v);
        } catch (IllegalStateException e) {
            System.out.println("primary " + e.getMessage());
        }
    }

    // jls: 15.12.4.2-220#2
    static void invocationArgumentAbrupt() {
        Target t = new Target();
        try {
            int v = t.call(side("a", 1), argBoom(), side("c", 3));
            System.out.println(v);
        } catch (IllegalStateException e) {
            System.out.println("argument " + e.getMessage());
        }
    }

    // jls: 15.9.4-110#2
    static void qualifyingNull() {
        Outer o = null;
        try {
            o.new Inner(side("arg", 1));
        } catch (NullPointerException e) {
            System.out.println("null qualifier " + e.getClass().getSimpleName());
        }
    }

    // jls: 15.9.4-110#3
    static void qualifyingAbrupt() {
        try {
            getOuter().new Inner(side("arg", 1));
        } catch (IllegalStateException e) {
            System.out.println("qualifier " + e.getMessage());
        }
    }

    // jls: 15.9.4-140#2
    static void creationArgumentAbrupt() {
        Outer o = new Outer();
        try {
            o.new Inner(side("a", 1), argBoom(), side("c", 3));
        } catch (IllegalStateException e) {
            System.out.println("argument " + e.getMessage());
        }
    }

    // jls: 15.12.4.4-200-B#2
    static void nullInterfaceTarget() {
        Job job = null;
        try {
            job.run();
        } catch (NullPointerException e) {
            System.out.println("null target " + e.getClass().getSimpleName());
        }
    }

    // jls: 12.3.3-130#1
    static void declaredNativeNoImplementation() {
        try {
            missing();
        } catch (UnsatisfiedLinkError e) {
            System.out.println("native declaration " + e.getClass().getSimpleName());
        }
    }

    // jls: 15.12.4.5-140
    static void nativeLinkFails() {
        try {
            missing();
        } catch (UnsatisfiedLinkError e) {
            System.out.println("native link " + e.getClass().getSimpleName());
        }
    }

    public static void main(String[] args) {
        staticFieldPrimaryAbrupt();
        instanceFieldPrimaryAbrupt();
        instanceFieldNullPrimary();
        invocationPrimaryAbrupt();
        invocationArgumentAbrupt();
        qualifyingNull();
        qualifyingAbrupt();
        creationArgumentAbrupt();
        nullInterfaceTarget();
        declaredNativeNoImplementation();
        nativeLinkFails();
    }
}
