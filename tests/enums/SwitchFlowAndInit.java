// Selector evaluation, only chosen arms, nested switches, and when a switch initializes an enum.
class SwitchFlowAndInit {
    enum Color { RED, GREEN, BLUE }
    enum Lazy {
        A,
        B;
        static {
            System.out.println("Lazy init");
        }
    }

    static int calls;
    static final StringBuilder trace = new StringBuilder();

    static Color next(Color value) {
        calls++;
        System.out.println("selector " + calls + " -> " + value);
        return value;
    }

    static int arm(String name, int value) {
        trace.append(name);
        return value;
    }

    static int chosen(Color c) {
        return switch (next(c)) {
            case RED -> arm("R", 1);
            case GREEN -> arm("G", 2);
            case BLUE -> arm("B", 3);
        };
    }

    static String fallthroughTrace(Color c) {
        trace.setLength(0);
        switch (c) {
            case RED:
                trace.append("r");
            case GREEN:
                trace.append("g");
            case BLUE:
                trace.append("b");
                break;
            default:
                trace.append("d");
        }
        return trace.toString();
    }

    enum InCtor {
        ONE(1), TWO(2), THREE(3);
        final int value;
        InCtor(int n) {
            value = switch (this) {
                case ONE -> n;
                case TWO -> n * 2;
                case THREE -> n * 3;
            };
        }
    }

    static String nested(Color outer, int inner) {
        return switch (outer) {
            case RED -> switch (inner) {
                case 0 -> "red0";
                case 1 -> "red1";
                default -> "red?";
            };
            case GREEN -> switch (inner) {
                case 0 -> "green0";
                default -> "green?";
            };
            case BLUE -> "blue";
        };
    }

    public static void main(String[] args) {
        trace.setLength(0);
        int result = chosen(Color.RED);
        System.out.println("chosen red=" + result + " calls=" + calls + " trace=" + trace);
        trace.setLength(0);
        result = chosen(Color.BLUE);
        System.out.println("chosen blue=" + result + " calls=" + calls + " trace=" + trace);
        for (Color c : Color.values()) {
            System.out.println(c + " fallthrough=" + fallthroughTrace(c) + " nested=" + nested(c, 0)
                    + " " + nested(c, 1));
        }
        for (InCtor i : InCtor.values()) {
            System.out.println("ctor " + i.name() + " value=" + i.value);
        }
        Lazy v = null;
        try {
            switch (v) {
                case A -> System.out.println("A");
                case B -> System.out.println("B");
            }
        } catch (NullPointerException e) {
            System.out.println("null switch " + e.getClass().getSimpleName());
        }
        System.out.println("after null switch, before any Lazy constant");
        System.out.println("touch " + Lazy.A);
        try {
            chosen(null);
        } catch (NullPointerException e) {
            System.out.println("method selector null threw NullPointerException");
        }
        System.out.println("final calls=" + calls);
    }
}
