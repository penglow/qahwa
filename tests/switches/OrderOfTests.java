// Order of selector, accessor, guard and body, and exceptions thrown by guards.
class OrderOfTests {
    static String log = "";

    record P(Object value) {
        public Object value() { log = log + "accessor;"; return value; }
    }

    static Object selector(int n) {
        log = log + "selector" + n + ";";
        return new P(n == 1 ? "text" : Integer.valueOf(n));
    }

    static boolean guardString(String s) {
        log = log + "guardString(" + s + ");";
        return s.length() > 2;
    }

    static boolean guardInt(int i) {
        log = log + "guardInt(" + i + ");";
        return i > 0;
    }

    static String run(int n) {
        log = "";
        String result = switch (selector(n)) {
            case P(String s) when guardString(s) -> "string " + s;
            case P(Integer i) when guardInt(i) -> "positive " + i;
            case P(Object o) -> "other " + o;
            default -> "none";
        };
        return result + " | " + log;
    }

    static boolean throwGuard(int n) {
        log = log + "throwGuard;";
        throw new IllegalStateException("guard " + n);
    }

    static String guardThrows(int n) {
        log = "";
        try {
            return switch (selector(n)) {
                case P(Integer i) when throwGuard(i) -> "yes";
                default -> "no";
            };
        } catch (IllegalStateException e) {
            return "caught " + e.getMessage() + " | " + log;
        }
    }

    static Boolean nullGuard() {
        log = log + "nullGuard;";
        return null;
    }

    static String guardNull() {
        log = "";
        try {
            return switch (selector(5)) {
                case P(Integer i) when nullGuard() -> "yes";
                default -> "no";
            };
        } catch (NullPointerException e) {
            return "NPE " + e.getMessage() + " | " + log;
        }
    }

    public static void main(String[] args) {
        System.out.println("run 1: " + run(1));
        System.out.println("run 3: " + run(3));
        System.out.println("run -2: " + run(-2));
        System.out.println("guard throws: " + guardThrows(4));
        System.out.println("guard null: " + guardNull());
        String check = run(1);
        System.out.println("check=" + check.split(" \\| ")[0]);
    }
}
