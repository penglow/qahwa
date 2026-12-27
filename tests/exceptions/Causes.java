/** JLS 11.3: causes, initCause and its errors, the Throwable(Throwable) constructor. */
class Causes {
    static class Own extends RuntimeException {
        Own(String m) { super(m); }
        public String toString() { return "Own<" + getMessage() + ">"; }
    }

    public static void main(String[] args) {
        Exception root = new IllegalArgumentException("root");
        Exception fresh = new Exception("fresh");
        System.out.println("fresh cause=" + fresh.getCause());
        Throwable ret = fresh.initCause(root);
        System.out.println("same=" + (ret == fresh) + " cause=" + fresh.getCause());
        try {
            fresh.initCause(new IllegalStateException("second"));
        } catch (IllegalStateException e) {
            System.out.println("overwrite: " + e.getMessage());
        }
        try {
            fresh.initCause(null);
        } catch (IllegalStateException e) {
            System.out.println("overwrite-null: " + e.getMessage());
        }
        Exception withCause = new Exception("with", root);
        System.out.println("with cause=" + withCause.getCause());
        try {
            withCause.initCause(null);
        } catch (IllegalStateException e) {
            System.out.println("again: " + e.getMessage());
        }
        Exception withNull = new Exception("nullcause", (Throwable) null);
        System.out.println("withNull cause=" + withNull.getCause());
        try {
            withNull.initCause(root);
        } catch (IllegalStateException e) {
            System.out.println("withNull init: " + e.getMessage());
        }
        Exception nullInit = new Exception("nullinit");
        System.out.println("nullInit returns=" + (nullInit.initCause(null) == nullInit) + " cause=" + nullInit.getCause());
        try {
            nullInit.initCause(root);
        } catch (IllegalStateException e) {
            System.out.println("nullInit after: " + e.getMessage());
        }
        Exception self = new Exception("self");
        try {
            self.initCause(self);
        } catch (IllegalArgumentException e) {
            System.out.println("self: " + e.getClass().getName() + " " + e.getMessage());
        }
        Exception self2 = new RuntimeException("self2");
        try {
            self2.initCause(self2);
        } catch (IllegalArgumentException e) {
            System.out.println("self2: " + e.getMessage());
        }
        // constructor (Throwable) uses the cause's toString as the message
        Own own = new Own("mine");
        Exception fromOwn = new Exception(own);
        System.out.println("fromOwn msg=" + fromOwn.getMessage() + " cause=" + fromOwn.getCause());
        Throwable fromRoot = new Throwable(root);
        System.out.println("fromRoot msg=" + fromRoot.getMessage() + " cause=" + fromRoot.getCause());
        Error err = new Error(fromRoot);
        System.out.println("err msg=" + err.getMessage() + " cause=" + err.getCause());
        RuntimeException r = new RuntimeException((Throwable) null);
        System.out.println("r msg=" + r.getMessage() + " cause=" + r.getCause());
        // deep chain via constructors
        Exception a = new Exception("a");
        Exception b = new Exception("b", a);
        Exception c = new Exception("c", b);
        System.out.println(c.getMessage() + "<-" + c.getCause().getMessage() + "<-" + c.getCause().getCause().getMessage() + " rootCause=" + (c.getCause().getCause().getCause() == null));
        // initCause on an Error
        Error e2 = new Error("e2");
        System.out.println("error init=" + (e2.initCause(a) == e2) + " " + e2.getCause());
        // a subclass may call initCause in its constructor
        Exception sub = new Sub();
        System.out.println("sub msg=" + sub.getMessage() + " cause=" + sub.getCause());
    }

    static class Sub extends Exception {
        Sub() {
            super("sub");
            initCause(new IllegalStateException("sub-cause"));
        }
    }
}
