public class SwitchUnnamedAndShadow {
    record Pair(Object a, Object b) {
        public Object a() { log.append("a;"); return a; }
        public Object b() { log.append("b;"); return b; }
    }
    static final StringBuilder log = new StringBuilder();

    static String eval(Object o) {
        return switch (o) {
            case Pair(String _, Integer _) -> "SI";
            case Pair(String s, _) when s.length() == 1 -> "S1:" + s;
            case Pair(_, Integer i) when i > 0 -> "IP:" + i;
            case Pair(_, _) -> "PP";
            case String _ -> "S";
            case Integer _ -> "I";
            case null -> "N";
            default -> "D";
        };
    }

    static String inst(Object o) {
        if (o instanceof Pair(String _, Integer n) && n > 5) return "big:" + n;
        if (o instanceof Pair(_, _)) return "anyPair";
        if (o instanceof String _) return "str";
        return "no";
    }

    public static void main(String[] args) {
        Object[] items = {
            new Pair("hi", 1),
            new Pair("x", "y"),
            new Pair(99, 5),
            new Pair(99, -1),
            new Pair(null, null),
            "abc",
            12,
            null,
            1.5,
        };
        for (Object it : items) {
            log.setLength(0);
            String e = eval(it);
            String l = log.toString();
            log.setLength(0);
            String i = inst(it);
            System.out.println(e + " [" + l + "] | " + i + " [" + log + "]");
        }
        try {
            var _ = "ignored";
            int _ = 123;
            System.out.println("unnamed-ok");
        } catch (Exception _) {
            System.out.println("err");
        }
    }
}
