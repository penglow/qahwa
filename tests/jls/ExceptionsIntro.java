/** JLS 11.1.1, 11.1.2, 11.3: kinds of exceptions and transfer of control to a catch clause. */
class ExceptionsIntro {
    static class MyRuntime extends RuntimeException {
        MyRuntime() { super("mine"); }
    }

    static class FailingInit {
        static { if (true) throw new RuntimeException("init"); }
    }

    static void caught(String label, Throwable t) {
        System.out.println(label + ": " + t.getClass().getSimpleName());
    }

    static int deep(int n) { return deep(n + 1) + 1; }

    static void methodThrower() { throw new IllegalStateException("method"); }

    // jls: 11.1.1-120-A.1#2
    static void runtimeExceptionSuperclass() {
        String s = null;
        try { s.length(); } catch (RuntimeException e) { caught("npe", e); }
        try { int z = 0; int x = 1 / z; System.out.println(x); } catch (RuntimeException e) { caught("div", e); }
        try { Object o = "x"; Integer i = (Integer) o; System.out.println(i); } catch (RuntimeException e) { caught("cast", e); }
        try { int[] a = new int[1]; System.out.println(a[1]); } catch (RuntimeException e) { caught("index", e); }
        try { Object[] a = new String[1]; a[0] = Integer.valueOf(1); } catch (RuntimeException e) { caught("store", e); }
        try { int[] a = new int[-1]; System.out.println(a); } catch (RuntimeException e) { caught("size", e); }
    }

    // jls: 11.1.1-120-A.2
    static void runTimeExceptionClasses() {
        try { throw new MyRuntime(); } catch (RuntimeException e) { System.out.println("caught " + e.getMessage()); }
    }

    // jls: 11.1.2-100-C-B
    static void linkErrorFromInit() {
        try { new FailingInit(); } catch (Throwable t) {
            System.out.println((t instanceof LinkageError) + " " + t.getClass().getSimpleName());
        }
    }

    // jls: 11.1.2-100-C-C
    static void virtualMachineErrorFromLimit() {
        try { deep(0); } catch (StackOverflowError e) {
            System.out.println((e instanceof VirtualMachineError) + " " + e.getClass().getSimpleName());
        }
    }

    // jls: 11.3-100
    static void nearestCatch() {
        try {
            try {
                throw new IllegalArgumentException("inner");
            } catch (IllegalArgumentException e) {
                System.out.println("inner caught " + e.getMessage());
            }
        } catch (RuntimeException e) {
            System.out.println("outer should not catch");
        }
        try {
            try {
                methodThrower();
            } catch (IllegalStateException e) {
                System.out.println("caller caught " + e.getMessage());
            }
        } catch (RuntimeException e) {
            System.out.println("outer should not catch");
        }
    }

    // jls: 11.3-210#1
    static void abruptUntilCatch() {
        StringBuilder order = new StringBuilder();
        try {
            order.append("try1 ");
            throw new RuntimeException("stop");
        } catch (RuntimeException e) {
            order.append("catch ");
        }
        order.append("after");
        System.out.println(order);
    }

    // jls: 11.3-220#1
    static void effectsBeforeThrowRemain() {
        int[] a = {0};
        String log = "";
        try {
            a[0] = 7;
            log = "before";
            throw new RuntimeException("stop");
        } catch (RuntimeException e) {
            System.out.println(a[0] + " " + log + " caught");
        }
    }

    // jls: 11.3-220#2
    static void nothingAfterThrowEvaluated() {
        boolean after = false;
        boolean catchRan = false;
        try {
            throw new RuntimeException("stop");
        } catch (RuntimeException e) {
            catchRan = true;
        }
        System.out.println("after=" + after + " catch=" + catchRan);
    }

    public static void main(String[] args) {
        runtimeExceptionSuperclass();
        runTimeExceptionClasses();
        linkErrorFromInit();
        virtualMachineErrorFromLimit();
        nearestCatch();
        abruptUntilCatch();
        effectsBeforeThrowRemain();
        nothingAfterThrowEvaluated();
    }
}
