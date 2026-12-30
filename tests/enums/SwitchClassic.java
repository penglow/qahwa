// The old switch form over enums: colon labels, break and fall through.
class SwitchClassic {
    enum Day { MON, TUE, WED, THU, FRI, SAT, SUN }
    enum Level {
        LOW { public String toString() { return "low"; } },
        MEDIUM,
        HIGH { public String toString() { return "high"; } }
    }

    static String kind(Day d) {
        switch (d) {
            case SAT: case SUN: return "weekend";
            default: return "weekday";
        }
    }

    static int oldExpression(Day d) {
        return switch (d) {
            case MON: yield 1;
            case TUE, WED: yield 2;
            case THU, FRI: yield 3;
            default: yield 0;
        };
    }

    static String fallthrough(Day d) {
        StringBuilder out = new StringBuilder();
        switch (d) {
            case MON: out.append("M");
            case TUE: out.append("T"); break;
            case WED: out.append("W");
            case THU: out.append("H"); break;
            default: out.append("D"); break;
        }
        return out.toString();
    }

    static String nested(Day d) {
        switch (d) {
            case SAT, SUN:
                switch (Level.HIGH) {
                    case LOW: return "low weekend";
                    case HIGH: return "high weekend";
                    default: return "medium weekend";
                }
            default:
                return "day " + oldExpression(d);
        }
    }

    enum SwitchInside {
        ALPHA(1), BETA(2), GAMMA(3);
        final int value;
        SwitchInside(int n) {
            switch (this) {
                case ALPHA: value = n; break;
                case BETA: value = n * 10; break;
                default: value = n * 100; break;
            }
        }
        boolean same(SwitchInside other) {
            switch (other) {
                case ALPHA: return this == ALPHA;
                case BETA: return this == BETA;
                default: return this == GAMMA;
            }
        }
        static String first() {
            SwitchInside x = ALPHA;
            switch (x) {
                case ALPHA: return "first is alpha";
                default: return "not alpha";
            }
        }
    }

    static Day pick() {
        System.out.println("selector evaluated");
        return Day.TUE;
    }

    public static void main(String[] args) {
        for (Day d : Day.values()) {
            System.out.println(d + " " + kind(d) + " " + oldExpression(d) + " [" + fallthrough(d)
                    + "] " + nested(d));
        }
        for (Level l : Level.values()) {
            System.out.println(l.name() + " " + l);
        }
        for (SwitchInside s : SwitchInside.values()) {
            System.out.println("inside " + s.name() + " value=" + s.value + " same=" + s.same(s)
                    + " alpha=" + s.same(SwitchInside.ALPHA));
        }
        System.out.println(SwitchInside.first());
        switch (pick()) {
            case TUE: System.out.println("picked TUE"); break;
            default: System.out.println("picked another"); break;
        }
    }
}
