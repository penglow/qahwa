/** Method names and lines of lambdas in every declaration position. */
class TraceNames {
    interface Maker { Runnable make(); }
    interface Task {
        default Runnable make() { return () -> fail("default method"); }
    }
    static class TaskImpl implements Task { }

    static void fail(String label) {
        throw new IllegalStateException(label);
    }
    static final Runnable STATIC_FIELD = () -> fail("static field");
    static final Runnable STATIC_BLOCK;
    static {
        STATIC_BLOCK = () -> fail("static block");
    }
    final Runnable instanceField = () -> fail("instance field");
    final Runnable constructor;
    TraceNames() {
        constructor = () -> fail("constructor");
    }
    static Runnable over(int x) {
        return () -> fail("over int " + x);
    }
    static Runnable over(String s) {
        return () -> fail("over string " + s);
    }
    static Runnable nested() {
        return () -> {
            Runnable inner = () -> fail("nested inner");
            inner.run();
        };
    }
    class Inner {
        Runnable make() { return () -> fail("inner class"); }
    }
    static Runnable local() {
        class Local {
            Runnable make() { return () -> fail("local class"); }
        }
        return new Local().make();
    }
    static Runnable anonymous() {
        Runnable r = new Runnable() {
            public void run() {
                Runnable lambda = () -> fail("anonymous class");
                lambda.run();
            }
        };
        return r;
    }
    static void report(String label, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException e) {
            System.out.println("[" + label + "]");
            for (StackTraceElement f : e.getStackTrace()) {
                System.out.println(f.getClassName() + "." + f.getMethodName() + ":" + f.getLineNumber());
            }
        }
    }

    public static void main(String[] args) {
        TraceNames self = new TraceNames();
        report("static field", STATIC_FIELD);
        report("static block", STATIC_BLOCK);
        report("instance field", self.instanceField);
        report("constructor", self.constructor);
        report("over int", over(1));
        report("over string", over("s"));
        report("nested", nested());
        report("inner", self.new Inner().make());
        report("local", local());
        report("anonymous", anonymous());
        report("default", new TaskImpl().make());
        throw new IllegalStateException("end");
    }
}
