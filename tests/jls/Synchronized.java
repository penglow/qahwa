/** JLS 14.19: synchronized statements and abrupt completion. */
class Synchronized {
    static Object lockThrows() { throw new IllegalStateException("lock"); }

    // jls: 14.19-300-A
    static void lockExpressionAbrupt() {
        try {
            synchronized (lockThrows()) {
                System.out.println("body should not run");
            }
        } catch (IllegalStateException e) {
            System.out.println("caught " + e.getMessage());
        }
    }

    // jls: 14.19-300-B
    static void nullLockThrows() {
        Object lock = null;
        try {
            synchronized (lock) {
                System.out.println("body should not run");
            }
        } catch (NullPointerException e) {
            System.out.println("null " + e.getClass().getSimpleName());
        }
    }

    // jls: 14.19-300-C-B
    static void blockAbruptReleasesMonitor() {
        Object lock = new Object();
        try {
            synchronized (lock) {
                System.out.println("inside");
                if (true) throw new IllegalArgumentException("block");
            }
        } catch (IllegalArgumentException e) {
            System.out.println("caught " + e.getMessage());
        }
        synchronized (lock) {
            System.out.println("reentered");
        }
    }

    public static void main(String[] args) {
        lockExpressionAbrupt();
        nullLockThrows();
        blockAbruptReleasesMonitor();
    }
}
