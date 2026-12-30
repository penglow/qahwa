public class SwitchAccessorThrows {
    static class BadToString extends RuntimeException {
        BadToString(String m) { super(m); }
        public String toString() { throw new IllegalStateException("toString boom"); }
    }

    static class NullToString extends RuntimeException {
        NullToString() { super("ignored"); }
        public String toString() { return null; }
    }

    static class BoomError extends Error {
        BoomError(String m) { super(m); }
    }

    record R(int kind) {
        public int kind() {
            return switch (kind) {
                case 1 -> throw new IllegalArgumentException("arg bad");
                case 2 -> throw new NullPointerException("npe msg");
                case 3 -> throw new BadToString("bts");
                case 4 -> throw new NullToString();
                case 5 -> throw new BoomError("err boom");
                default -> kind;
            };
        }
    }

    record Outer(Inner a, int b) {
        public Inner a() { return a; }
        public int b() { throw new IllegalStateException("outer b"); }
    }

    record Inner(int x) {
        public int x() { throw new IllegalArgumentException("inner x"); }
    }

    static void run(R r) {
        try {
            int res = switch (r) {
                case R(int k) -> k;
            };
            System.out.println("ok=" + res);
        } catch (Throwable t) {
            System.out.println(t.getClass().getName() + " | " + t.getMessage() + " | cause=" +
                (t.getCause() == null ? "null" : t.getCause().getClass().getName()));
        }
    }

    static void runInstanceof(R r) {
        try {
            if (r instanceof R(int k)) {
                System.out.println("inst ok=" + k);
            }
        } catch (Throwable t) {
            System.out.println("inst " + t.getClass().getName() + " | " + t.getMessage() + " | cause=" +
                (t.getCause() == null ? "null" : t.getCause().getClass().getName()));
        }
    }

    static void runOrder() {
        try {
            int res = switch (new Outer(new Inner(1), 2)) {
                case Outer(Inner(int x), int b) -> x + b;
            };
            System.out.println("order=" + res);
        } catch (MatchException e) {
            System.out.println("order cause=" + e.getCause().getClass().getName() + ":" + e.getCause().getMessage());
        }
    }

    public static void main(String[] args) {
        for (int k : new int[] { 0, 1, 2, 3, 4, 5 }) {
            run(new R(k));
            runInstanceof(new R(k));
        }
        runOrder();
    }
}
