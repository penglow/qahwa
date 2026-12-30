public class ComboClassInitCycle {
    static final StringBuilder log = new StringBuilder();

    static class A {
        static final int X = init();
        static int init() {
            log.append("A.init(B.Y=").append(B.Y).append(");");
            return 10;
        }
    }

    static class B {
        static final int Y = init();
        static int init() {
            log.append("B.init(A.X=").append(A.X).append(");");
            return 20;
        }
    }

    enum E {
        ONE(1), TWO(2);
        final int v;
        static final int SUM = ONE.v + TWO.v;
        static { log.append("E.static(SUM=").append(SUM).append(");"); }
        E(int v) {
            this.v = v;
            log.append("E.ctor(").append(name()).append(");");
        }
    }

    static class FailOnce {
        static {
            if (true) throw new RuntimeException("boom");
        }
        static int x = 1;
    }

    public static void main(String[] args) {
        System.out.println("A.X=" + A.X + " B.Y=" + B.Y);
        System.out.println("E.SUM=" + E.SUM);
        try { System.out.println(FailOnce.x); }
        catch (Throwable t) {
            System.out.println("f1=" + t.getClass().getName() + ":" + t.getCause().getMessage());
        }
        try { System.out.println(FailOnce.x); }
        catch (Throwable t) {
            System.out.println("f2=" + t.getClass().getName());
        }
        System.out.println("log=" + log);
    }
}
