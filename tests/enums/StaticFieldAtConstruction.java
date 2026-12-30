// Static fields seen from constructors and constant arguments of an enum.
class StaticFieldAtConstruction {
    enum Probe {
        FIRST(snapshot("arg FIRST")),
        SECOND(snapshot("arg SECOND"));

        static int x = 5;
        static final int K = 7;
        static final String S = "text";
        static final String S2 = new String("later");
        static Integer box = 9;
        final String seen;

        Probe(String seen) {
            this.seen = seen;
            System.out.println("constructor " + seen + " sees " + report());
        }

        String report() {
            return "x=" + x + " K=" + K + " S=" + S + " S2=" + S2 + " box=" + box
                    + " FIRST=" + FIRST + " SECOND=" + SECOND;
        }

        static String snapshot(String tag) {
            System.out.println(tag + " sees x=" + x + " K=" + K + " S=" + S + " S2=" + S2
                    + " box=" + box + " FIRST=" + FIRST + " SECOND=" + SECOND);
            return tag;
        }
    }

    enum Counters {
        ONE(1),
        TWO(2),
        THREE(3);
        static int created;
        final int n;
        Counters(int n) {
            this.n = n;
            note();
        }
        static void note() {
            created++;
            System.out.println("created count=" + created);
        }
    }

    public static void main(String[] args) {
        System.out.println("main " + Probe.FIRST.seen + "," + Probe.SECOND.seen);
        System.out.println("after " + Probe.FIRST.report());
        System.out.println("after " + Probe.SECOND.report());
        System.out.println("statics " + Probe.x + " " + Probe.K + " " + Probe.S + " " + Probe.S2 + " " + Probe.box);
        for (Counters c : Counters.values()) {
            System.out.println("counter " + c.name() + " n=" + c.n);
        }
        System.out.println("created total " + Counters.created);
    }
}
