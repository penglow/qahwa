public class SwitchAccessorCaching {
    static int callsA, callsB;

    record Pair(Object a, Object b) {
        public Object a() { callsA++; return a; }
        public Object b() { callsB++; return b; }
    }

    record Box(String s) {
        public String s() { callsA++; return s; }
    }

    static String checkTotalThenSpecific(Pair p) {
        return switch (p) {
            case Pair(Object o, Object q) when o instanceof String s && s.length() > 5 -> "G1";
            case Pair(String s, Integer i) -> "G2:" + s + i;
            case Pair(String s, String t) -> "G3:" + s + t;
            case Pair(Object o, Object q) -> "G4";
        };
    }

    static String checkTotalBox(Box b) {
        return switch (b) {
            case Box(String s) when s != null && s.startsWith("a") -> "A";
            case Box(String s) when s != null && s.startsWith("b") -> "B";
            case Box(String s) -> "C:" + s;
        };
    }

    static String checkGuardedSame(Pair p) {
        return switch (p) {
            case Pair(String s, Integer i) when i > 10 -> "BIG";
            case Pair(String s, Integer i) when i > 0 -> "POS";
            case Pair(String s, Integer i) -> "NONPOS";
            case Pair(Object a, Object b) -> "OTHER";
        };
    }

    static String checkRecordReuse(Object o) {
        return switch (o) {
            case Pair(String a, String b) when a.equals(b) -> "EQ";
            case Pair(String a, String b) -> "NEQ";
            case Box(String s) when s.length() == 1 -> "ONE";
            case Box(String s) -> "BOX:" + s;
            default -> "DEF";
        };
    }

    public static void main(String[] args) {
        Pair[] ps = {
            new Pair("hello!", 1),
            new Pair("hi", 2),
            new Pair("hi", "there"),
            new Pair(1, 2),
            new Pair(null, null),
        };
        for (Pair p : ps) {
            callsA = callsB = 0;
            System.out.println("tts=" + checkTotalThenSpecific(p) + " a=" + callsA + " b=" + callsB);
            callsA = callsB = 0;
            System.out.println("gs=" + checkGuardedSame(p) + " a=" + callsA + " b=" + callsB);
            callsA = callsB = 0;
            System.out.println("rr=" + checkRecordReuse(p) + " a=" + callsA + " b=" + callsB);
        }
        for (String s : new String[] { "abc", "bcd", "cde", null }) {
            callsA = callsB = 0;
            System.out.println("tb=" + checkTotalBox(new Box(s)) + " a=" + callsA);
        }
    }
}
