public class PatternAccessorManyTimes {
    static final StringBuilder log = new StringBuilder();
    record R(Object x, Object y) {
        public Object x() { log.append("x;"); return x; }
        public Object y() { log.append("y;"); return y; }
    }
    record S(String a, int b) {
        public String a() { log.append("a;"); return a; }
        public int b() { log.append("b;"); return b; }
    }

    static String m1(R r) {
        return switch (r) {
            case R(Object a, Object b) when a == null -> "r0";
            case R(Object a, String s) -> "r1:" + s;
            case R(String s, Object b) -> "r2:" + s;
            case R(Integer i, Integer j) -> "r3:" + (i + j);
            case R(Object a, Object b) -> "r4";
        };
    }

    static String m2(S s) {
        return switch (s) {
            case S(String a, int b) when b == 1 -> "s1";
            case S(String a, int b) when b == 2 -> "s2";
            case S(String a, int b) when "z".equals(a) -> "s3";
            case S(String a, int b) -> "s4";
        };
    }

    static String m3(R r) {
        return switch (r) {
            case R(String a, String b) when a.equals(b) -> "eq";
            case R(String a, Integer b) when b > 0 -> "si";
            case R(String a, Object b) -> "so";
            case R(Object a, Object b) -> "oo";
        };
    }

    public static void main(String[] args) {
        for (R r : new R[] {
            new R(null, "a"), new R(1, "a"), new R("a", 1), new R(2, 3), new R(1.0, 2.0), new R("a", "b")
        }) {
            log.setLength(0);
            System.out.println("m1=" + m1(r) + " | " + log);
            log.setLength(0);
            System.out.println("m3=" + m3(r) + " | " + log);
        }
        for (S s : new S[] { new S("a", 1), new S("a", 2), new S("z", 3), new S("q", 4) }) {
            log.setLength(0);
            System.out.println("m2=" + m2(s) + " | " + log);
        }
    }
}
