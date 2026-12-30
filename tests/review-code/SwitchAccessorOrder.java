public class SwitchAccessorOrder {
    static final StringBuilder log = new StringBuilder();

    record Inner(Object x, Object y) {
        public Object x() {
            log.append("Inner.x;");
            return x;
        }
        public Object y() {
            log.append("Inner.y;");
            return y;
        }
    }

    record Outer(Inner a, Object b) {
        public Inner a() {
            log.append("Outer.a;");
            return a;
        }
        public Object b() {
            log.append("Outer.b;");
            return b;
        }
    }

    record Triple(Object p, Object q, Object r) {
        public Object p() {
            log.append("p;");
            return p;
        }
        public Object q() {
            log.append("q;");
            return q;
        }
        public Object r() {
            log.append("r;");
            return r;
        }
    }

    static String matchOuter(Object o) {
        return switch (o) {
            case Outer(Inner(String sx, Integer iy), String sb) -> "M1:" + sx + "," + iy + "," + sb;
            case Outer(Inner(Object ox, Object oy), Object ob) -> "M2:" + ox + "," + oy + "," + ob;
            default -> "DEF";
        };
    }

    static String matchTriple(Triple t) {
        return switch (t) {
            case Triple(String s1, Integer i1, Boolean b1) -> "T1";
            case Triple(String s2, String s3, Object o3) -> "T2";
            case Triple(Object o1, Object o2, Object o3) -> "T3";
        };
    }

    static String matchGuardOrder(Outer o) {
        return switch (o) {
            case Outer(Inner(String sx, Object oy), String sb) when side("g1") -> "G1";
            case Outer(Inner(String sx, Integer iy), Object ob) when side("g2") -> "G2";
            case Outer(Inner(Object ox, Object oy), Object ob) -> "G3";
        };
    }

    static boolean side(String s) {
        log.append(s).append(";");
        return false;
    }

    public static void main(String[] args) {
        Outer[] outs = {
            new Outer(new Inner("hi", 1), "ok"),
            new Outer(new Inner("hi", "notint"), "ok"),
            new Outer(new Inner(1, 2), "ok"),
            new Outer(new Inner("hi", 1), 99),
            new Outer(null, "ok"),
        };
        for (Outer o : outs) {
            log.setLength(0);
            System.out.println(matchOuter(o) + " | " + log);
        }
        for (Outer o : outs) {
            log.setLength(0);
            System.out.println(matchGuardOrder(o) + " | " + log);
        }
        Triple[] ts = {
            new Triple("a", 1, true),
            new Triple("a", "b", 2),
            new Triple(1, 2, 3),
            new Triple("a", 1, "x"),
        };
        for (Triple t : ts) {
            log.setLength(0);
            System.out.println(matchTriple(t) + " | " + log);
        }
    }
}
