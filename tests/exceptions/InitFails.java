/** JLS 12.4.2: a failed static initializer gives ExceptionInInitializerError, then NoClassDefFoundError. */
class InitFails {
    static class Bad {
        static int x = 1;
        static {
            System.out.println("Bad init");
            if (true) throw new RuntimeException("boom");
        }
    }
    static class Bad2 {
        static int y = 2;
        static {
            System.out.println("Bad2 init");
            if (true) throw new IllegalStateException("boom2");
        }
    }
    static class Sub2 extends Bad2 {
        static int z = 3;
    }
    static class Err {
        static int q = 4;
        static {
            System.out.println("Err init");
            if (true) throw new AssertionError("as-is");
        }
    }
    static void show(String tag, Throwable t) {
        System.out.println(tag + " class=" + t.getClass().getName());
        System.out.println(tag + " msg=" + t.getMessage());
        System.out.println(tag + " str=" + t);
        Throwable c = t.getCause();
        System.out.println(tag + " cause=" + (c == null ? "null" : c.toString()));
        if (t instanceof ExceptionInInitializerError) {
            Throwable ex = ((ExceptionInInitializerError) t).getException();
            System.out.println(tag + " getException=" + (ex == null ? "null" : ex.getClass().getName() + " " + ex.getMessage()));
        }
    }
    public static void main(String[] args) {
        try {
            System.out.println("use Bad " + Bad.x);
        } catch (Throwable t) {
            show("bad-first", t);
        }
        try {
            System.out.println("use Bad " + Bad.x);
        } catch (Throwable t) {
            show("bad-second", t);
        }
        try {
            System.out.println("use Sub2 " + Sub2.z);
        } catch (Throwable t) {
            show("sub-first", t);
        }
        try {
            System.out.println("use Sub2 " + Sub2.z);
        } catch (Throwable t) {
            show("sub-second", t);
        }
        try {
            System.out.println("use Bad2 " + Bad2.y);
        } catch (Throwable t) {
            show("super-after", t);
        }
        try {
            System.out.println("use Err " + Err.q);
        } catch (Throwable t) {
            show("err-first", t);
        }
        try {
            System.out.println("use Err " + Err.q);
        } catch (Throwable t) {
            show("err-second", t);
        }
        System.out.println("end");
    }
}
