// An accessor that throws during record pattern matching: MatchException, message, cause and trace
// (JLS 14.30.2).
class UncaughtAccessorPattern {
    record Measurement(int value, String unit) {
        public int value() {
            if (value < 0) {
                throw new IllegalStateException("bad measurement " + value);
            }
            return value;
        }

        public String unit() {
            return unit;
        }

        int doubled() {
            return value * 2;
        }
    }

    static boolean positive(Object o) {
        return o instanceof Measurement(var value, String unit);
    }

    static Measurement good() {
        return new Measurement(12, "cm");
    }

    public static void main(String[] args) {
        Measurement m = good();
        System.out.println(m);
        System.out.println(m.doubled());
        System.out.println(m.unit());
        System.out.println(m.equals(new Measurement(12, "cm")));
        System.out.println(positive(new Measurement(3, "cm")));
        System.out.println(positive("not a measurement"));
        System.out.println(positive(null));
        logSummary();
        System.out.println("about to match a bad measurement");
        System.out.println(positive(new Measurement(-4, "cm")));
        System.out.println("not reached");
    }

    static void logSummary() {
        Measurement[] all = { new Measurement(1, "a"), new Measurement(2, "b") };
        for (Measurement m : all) {
            System.out.println(m.value() + m.unit() + m.hashCode());
        }
    }
}
