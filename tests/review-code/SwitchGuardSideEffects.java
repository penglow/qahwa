public class SwitchGuardSideEffects {
    static final StringBuilder log = new StringBuilder();
    static int counter = 0;

    static boolean g(String name, boolean res) {
        log.append(name).append("=").append(res).append(";");
        counter++;
        return res;
    }

    static boolean throwingGuard(String name) {
        log.append(name).append("!throw;");
        throw new IllegalStateException("guard-" + name);
    }

    record R(int x, String s) {
        public int x() {
            log.append("acc.x;");
            return x;
        }
        public String s() {
            log.append("acc.s;");
            return s;
        }
    }

    static String eval(Object o) {
        return switch (o) {
            case R(int x, String s) when g("g1", x > 10) && g("g2", s != null) -> "M1";
            case R(int x, String s) when g("g3", x == 5) || g("g4", "ok".equals(s)) -> "M2";
            case R(int x, String s) when x == 7 && throwingGuard("g5") -> "M3";
            case R(int x, String s) -> "M4:" + x;
            case String s when g("s1", s.length() == 1) -> "S1";
            case String s when g("s2", s.equals("err")) && throwingGuard("s2") -> "S2";
            case String s -> "S3";
            case null -> "NULL";
            default -> "DEF";
        };
    }

    static String mutateInGuard(int[] box) {
        Object o = "test";
        return switch (o) {
            case String s when (++box[0]) > 1 -> "first:" + box[0];
            case String s when (++box[0]) > 1 -> "second:" + box[0];
            default -> "def:" + box[0];
        };
    }

    public static void main(String[] args) {
        Object[] items = {
            new R(20, "hi"),
            new R(20, null),
            new R(5, "no"),
            new R(1, "ok"),
            new R(7, "no"),
            "a",
            "err",
            "zz",
            null,
            99,
        };
        for (Object it : items) {
            log.setLength(0);
            try {
                System.out.println(eval(it) + " | " + log);
            } catch (IllegalStateException e) {
                System.out.println("EX:" + e.getMessage() + " | " + log);
            }
        }
        int[] b = { 0 };
        System.out.println("mut=" + mutateInGuard(b) + " end=" + b[0]);
        System.out.println("counter=" + counter);
    }
}
