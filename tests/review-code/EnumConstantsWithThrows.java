public class EnumConstantsWithThrows {
    static final StringBuilder log = new StringBuilder();

    enum BadConst {
        A(1), B(2);
        final int v;
        BadConst(int v) {
            log.append("ctor(").append(v).append(");");
            if (v == 2) throw new IllegalStateException("bad B");
            this.v = v;
        }
    }

    enum BadStatic {
        X;
        static {
            log.append("badStatic;");
            if (true) throw new IllegalArgumentException("static fail");
        }
    }

    enum BadSwitch {
        P, Q;
        static {
            log.append("badSwitch;");
            if (true) throw new RuntimeException("switch fail");
        }
    }

    static void run(String label, Runnable r) {
        try {
            r.run();
            System.out.println(label + ": ok");
        } catch (Throwable t) {
            String cause = t.getCause() == null ? "null" : t.getCause().getClass().getName() + ":" + t.getCause().getMessage();
            System.out.println(label + ": " + t.getClass().getName() + " cause=" + cause);
        }
    }

    public static void main(String[] args) {
        run("BadConst.A", () -> System.out.println(BadConst.A));
        run("BadConst.B", () -> System.out.println(BadConst.B));
        run("BadConst.values", () -> System.out.println(BadConst.values().length));
        run("BadStatic.valueOf", () -> System.out.println(BadStatic.valueOf("X")));
        run("BadStatic.X", () -> System.out.println(BadStatic.X));
        run("BadSwitch.Q", () -> System.out.println(BadSwitch.Q));
        run("BadSwitch.ec", () -> System.out.println(BadSwitch.class.getEnumConstants()));
        System.out.println("log=" + log);
    }
}
