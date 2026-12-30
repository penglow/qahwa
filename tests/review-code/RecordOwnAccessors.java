public class RecordOwnAccessors {
    static final StringBuilder log = new StringBuilder();

    record Custom(String a, int b) {
        public String a() {
            log.append("acc.a;");
            return a == null ? "" : a.toUpperCase();
        }
        public int b() {
            log.append("acc.b;");
            if (b < 0) throw new IllegalStateException("neg:" + b);
            return b * 2;
        }
    }

    record OverrideAll(String x, int y) {
        public boolean equals(Object o) {
            log.append("eq;");
            return o instanceof OverrideAll other && x.equalsIgnoreCase(other.x);
        }
        public int hashCode() {
            log.append("hc;");
            return x.toLowerCase().hashCode();
        }
        public String toString() {
            log.append("ts;");
            return "<" + x + ":" + y + ">";
        }
    }

    public static void main(String[] args) {
        Custom c1 = new Custom("hi", 3);
        Custom c2 = new Custom("HI", 3);
        log.setLength(0);
        System.out.println("eq=" + c1.equals(c2) + " h=" + c1.hashCode() + " ts=" + c1 + " log=" + log);

        log.setLength(0);
        String m = switch (c1) {
            case Custom(String s, int n) -> s + "#" + n;
        };
        System.out.println("sw=" + m + " log=" + log);

        Custom bad = new Custom("ok", -5);
        System.out.println("badEq=" + bad.equals(new Custom("ok", -5)) + " badH=" + bad.hashCode() + " badTs=" + bad);
        try {
            boolean r = bad instanceof Custom(String s, int n);
            System.out.println("inst=" + r);
        } catch (MatchException e) {
            System.out.println("instEx=" + e.getMessage() + " cause=" + e.getCause().getClass().getName());
        }

        OverrideAll o1 = new OverrideAll("AbC", 1);
        OverrideAll o2 = new OverrideAll("abc", 9);
        log.setLength(0);
        System.out.println("ov=" + o1.equals(o2) + " h=" + (o1.hashCode() == o2.hashCode()) + " ts=" + o1 + " log=" + log);
    }
}
