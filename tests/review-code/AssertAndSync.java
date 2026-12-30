public class AssertAndSync {
    static final StringBuilder log = new StringBuilder();
    static int side = 0;

    static boolean boom() {
        side++;
        throw new IllegalStateException("assert ran!");
    }

    static String syncReturn(Object lock, int mode) {
        try {
            synchronized (lock) {
                log.append("in;");
                if (mode == 1) return "ret";
                if (mode == 2) throw new IllegalArgumentException("ex");
                return "ok";
            }
        } catch (RuntimeException e) {
            log.append("catch:").append(e.getClass().getSimpleName()).append(";");
            return "caught:" + e.getMessage();
        } finally {
            log.append("fin;");
        }
    }

    static synchronized String syncMethod(int x) {
        log.append("sm(").append(x).append(");");
        if (x < 0) throw new IllegalStateException("neg");
        return "sm:" + x;
    }

    synchronized String syncInstMethod(int x) {
        log.append("sim(").append(x).append(");");
        return "sim:" + x;
    }

    static int syncInLoop(Object lock) {
        int sum = 0;
        for (int i = 0; i < 5; i++) {
            synchronized (lock) {
                if (i == 2) continue;
                if (i == 4) break;
                sum += i;
            }
        }
        return sum;
    }

    public static void main(String[] args) {
        assert false;
        assert false : boom();
        assert boom() : "msg";
        System.out.println("side=" + side);

        Object lock = new Object();
        for (int m : new int[] { 0, 1, 2 }) {
            log.setLength(0);
            System.out.println(syncReturn(lock, m) + " | " + log);
            log.setLength(0);
            System.out.println(syncReturn(null, m) + " | " + log);
        }
        log.setLength(0);
        System.out.println(syncMethod(5) + " | " + log);
        log.setLength(0);
        try { syncMethod(-1); } catch (IllegalStateException e) { System.out.println("smEx=" + e.getMessage() + " | " + log); }
        System.out.println(new AssertAndSync().syncInstMethod(9));
        System.out.println("loop=" + syncInLoop(lock));
        try {
            Object n = null;
            synchronized (n) { System.out.println("bad"); }
        } catch (NullPointerException e) {
            System.out.println("syncNull=" + e.getMessage());
        }
    }
}
