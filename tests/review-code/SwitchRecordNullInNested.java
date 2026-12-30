public class SwitchRecordNullInNested {
    record A(B b) {}
    record B(Object x) {
        public Object x() { log.append("B.x;"); return x; }
    }
    static final StringBuilder log = new StringBuilder();

    static String match(Object o) {
        return switch (o) {
            case A(B(String s)) when s.isEmpty() -> "empty";
            case A(B(String s)) -> "str:" + s;
            case A(B(Object x)) -> "any:" + x;
            case A(Object b) -> "nullB:" + b;
            case null -> "null";
            default -> "other";
        };
    }

    static String matchInst(Object o) {
        if (o instanceof A(B(String s))) return "S:" + s;
        if (o instanceof A(B(var x))) return "X:" + x;
        if (o instanceof A(var b)) return "B:" + b;
        return "NO";
    }

    public static void main(String[] args) {
        Object[] items = {
            new A(new B("")),
            new A(new B("hi")),
            new A(new B(42)),
            new A(new B(null)),
            new A(null),
            null,
            "z",
        };
        for (Object it : items) {
            log.setLength(0);
            String m = match(it);
            String lm = log.toString();
            log.setLength(0);
            String mi = matchInst(it);
            System.out.println(m + " [" + lm + "] | " + mi + " [" + log + "]");
        }
    }
}
