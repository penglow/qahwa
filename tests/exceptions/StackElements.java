/** Throwable API: StackTraceElement contents, setStackTrace, getStackTrace copy, fillInStackTrace. */
class StackElements {
    static final RuntimeException INIT;

    static {
        INIT = new IllegalStateException("in static initializer");
    }

    static class Outer {
        static class Inner {
            void instanceMethod() {
                new RuntimeException("inner instance").printStackTrace(System.out);
            }
        }
    }

    static class WithCtor {
        final RuntimeException exception;
        WithCtor() {
            exception = new RuntimeException("in constructor");
        }
    }

    static void staticMethod() {
        new RuntimeException("static method").printStackTrace(System.out);
    }

    static void print(String name, Throwable t) {
        System.out.println("== " + name);
        StackTraceElement[] st = t.getStackTrace();
        System.out.println("len=" + st.length);
        for (int i = 0; i < st.length && i < 4; i++) {
            StackTraceElement e = st[i];
            System.out.println(i + " " + e.getClassName() + " " + e.getMethodName() + " " + e.getFileName()
                    + " " + e.getLineNumber() + " | " + e);
        }
    }

    static void refill(RuntimeException e) {
        e.fillInStackTrace();
    }

    static void callFromAnonymous() {
        Runnable r = new Runnable() {
            public void run() {
                new RuntimeException("anonymous").printStackTrace(System.out);
            }
        };
        r.run();
    }

    static RuntimeException helper() {
        return new RuntimeException("helper");
    }

    public static void main(String[] args) {
        RuntimeException local = new RuntimeException("main local");
        print("main local", local);
        print("static init", INIT);
        staticMethod();
        new Outer.Inner().instanceMethod();
        print("ctor field", new WithCtor().exception);
        callFromAnonymous();
        RuntimeException re = new RuntimeException("first");
        try {
            try {
                throw re;
            } catch (RuntimeException e1) {
                try {
                    throw e1;
                } catch (RuntimeException e2) {
                    throw e2;
                }
            }
        } catch (RuntimeException e3) {
            print("rethrown", e3);
        }
        RuntimeException filled = new RuntimeException("filled");
        print("before fill", filled);
        refill(filled);
        print("after fill", filled);
        RuntimeException manual = new RuntimeException("manual");
        manual.setStackTrace(new StackTraceElement[]{
            new StackTraceElement("Dummy", "work", "Dummy.java", 42),
            new StackTraceElement("X", "y", null, -1),
            new StackTraceElement("A", "b", "A.java", 0)
        });
        print("manual", manual);
        manual.printStackTrace(System.out);
        RuntimeException empty = new RuntimeException("empty");
        empty.setStackTrace(new StackTraceElement[0]);
        print("empty", empty);
        empty.printStackTrace(System.out);
        try {
            empty.setStackTrace(null);
        } catch (NullPointerException e) {
            System.out.println("null stack: " + e.getMessage());
        }
        RuntimeException orig = new RuntimeException("orig");
        StackTraceElement[] arr = orig.getStackTrace();
        StackTraceElement first = arr[0];
        arr[0] = new StackTraceElement("Hack", "hack", "Hack.java", 99);
        System.out.println("copy same element=" + (orig.getStackTrace()[0] == first));
        System.out.println("copy first=" + orig.getStackTrace()[0]);
        RuntimeException orig2 = new RuntimeException("orig2");
        StackTraceElement[] given = { new StackTraceElement("One", "one", "One.java", 1) };
        orig2.setStackTrace(given);
        given[0] = new StackTraceElement("Two", "two", "Two.java", 2);
        System.out.println("set copy=" + orig2.getStackTrace()[0]);
        RuntimeException ret = new RuntimeException("ret");
        System.out.println("fill returns same=" + (ret.fillInStackTrace() == ret));
        print("from helper", helper());
    }
}
