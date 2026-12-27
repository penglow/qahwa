/** JLS 8.4.6, 8.4.8.3: overriding methods may throw fewer or narrower checked exceptions and any unchecked ones. */
class UncheckedInOverride {
    static class A extends Exception { A(String m) { super(m); } }
    static class B extends Exception { B(String m) { super(m); } }
    static class SubA extends A { SubA() { super("subA"); } }

    static class Base {
        void two() throws A, B { System.out.println("Base.two"); }
        void one() throws Exception { System.out.println("Base.one"); }
        void none() { System.out.println("Base.none"); }
        int value() throws java.io.IOException { return 1; }
    }
    static class Sub extends Base {
        void two() throws A { System.out.println("Sub.two"); }
        void one() { System.out.println("Sub.one"); }
        void none() throws IllegalStateException { System.out.println("Sub.none"); }
        int value() { return 2; }
        void extraUnchecked(int k) { if (k < 0) throw new IllegalArgumentException("neg"); }
    }
    interface I {
        void run() throws Exception;
        default void def() throws java.io.IOException { System.out.println("I.def"); }
    }
    interface J extends I {
        void run() throws A;
        default void def() { System.out.println("J.def"); }
    }
    static class Impl implements J {
        public void run() { System.out.println("Impl.run"); }
    }
    static class ImplI implements I {
        public void run() throws B {
            System.out.println("ImplI.run");
            throw new B("implB");
        }
    }

    static <T extends Base> void genericCall(T t) throws Exception {
        t.one();
        t.two();
        t.none();
    }

    static void thrower() throws A {
        throw new SubA();
    }

    public static void main(String[] args) {
        Base asBase = new Sub();
        Sub asSub = new Sub();
        try {
            asBase.two();
        } catch (A | B e) {
            System.out.println("catch base two");
        }
        try {
            asSub.two();
        } catch (A e) {
            System.out.println("catch sub two " + e.getMessage());
        }
        try {
            asBase.one();
        } catch (Exception e) {
            System.out.println("catch base one");
        }
        asSub.one();
        asBase.none();
        asSub.none();
        try {
            int v = asBase.value();
            System.out.println("base value " + v);
        } catch (java.io.IOException e) {
            System.out.println("io");
        }
        int v2 = asSub.value();
        System.out.println("sub value " + v2);
        I i = new Impl();
        J j = new Impl();
        try {
            i.run();
        } catch (Exception e) {
            System.out.println("i caught");
        }
        try {
            j.run();
        } catch (A e) {
            System.out.println("j caught A");
        }
        try {
            i.def();
        } catch (java.io.IOException e) {
            System.out.println("i def caught");
        }
        j.def();
        I implI = new ImplI();
        try {
            implI.run();
        } catch (Exception e) {
            System.out.println("implI caught " + e.getClass().getSimpleName());
        }
        try {
            genericCall(asSub);
        } catch (Exception e) {
            System.out.println("generic caught");
        }
        try {
            asBase.getClass();
            asSub.extraUnchecked(-1);
        } catch (IllegalArgumentException e) {
            System.out.println("unchecked " + e.getMessage());
        }
        try {
            thrower();
        } catch (A e) {
            System.out.println("thrower " + e.getClass().getSimpleName() + " " + e.getMessage());
        }
        Base anon = new Base() {
            void one() { System.out.println("Anon.one"); }
        };
        try {
            anon.one();
        } catch (Exception e) {
            System.out.println("no");
        }
        System.out.println("end");
    }
}
