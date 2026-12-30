public class ComboTryFinallyPattern {
    static final StringBuilder log = new StringBuilder();

    record Res(String name, boolean failAcc, boolean failClose) implements AutoCloseable {
        public String name() {
            log.append("acc(").append(name).append(");");
            if (failAcc) throw new IllegalStateException("acc-fail:" + name);
            return name;
        }
        public void close() {
            log.append("close(").append(name).append(");");
            if (failClose) throw new IllegalArgumentException("close-fail:" + name);
        }
    }

    static String run(Res r, boolean match) {
        try (Res x = r) {
            log.append("try;");
            if (!match) return "skip";
            return switch (x) {
                case Res(String n, boolean fa, boolean fc) when n.startsWith("a") -> {
                    log.append("hit-a;");
                    yield "A:" + n;
                }
                case Res(String n, boolean fa, boolean fc) -> {
                    log.append("hit-other;");
                    yield "O:" + n;
                }
            };
        } catch (MatchException e) {
            log.append("matchEx;");
            return "ME:" + e.getCause().getMessage() + " sup=" + e.getSuppressed().length;
        } catch (Exception e) {
            log.append("ex;");
            return "EX:" + e.getClass().getSimpleName() + ":" + e.getMessage();
        } finally {
            log.append("finally;");
        }
    }

    public static void main(String[] args) {
        Res[] rs = {
            new Res("alpha", false, false),
            new Res("beta", false, true),
            new Res("bad", true, false),
            new Res("both", true, true),
        };
        for (Res r : rs) {
            log.setLength(0);
            System.out.println(run(r, true) + " | " + log);
        }
        log.setLength(0);
        System.out.println(run(new Res("gamma", false, true), false) + " | " + log);
    }
}
