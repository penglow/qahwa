import java.util.function.*;

public class EnumWithRecordsAndLambdas {
    enum Mode {
        FAST(x -> x * 2) {
            record Info(String label, int factor) {}
            String tag() {
                Info i = new Info("fast", 2);
                return switch (i) {
                    case Info(var l, int f) -> l + ":" + f;
                };
            }
        },
        SLOW(x -> {
            record Temp(int v) { int out() { return v + 10; } }
            return new Temp(x).out();
        }) {
            String tag() {
                IntUnaryOperator inner = n -> switch (n) {
                    case 0 -> 1;
                    default -> n * 3;
                };
                return "slow:" + inner.applyAsInt(4);
            }
        };

        final IntUnaryOperator fn;
        Mode(IntUnaryOperator fn) { this.fn = fn; }
        abstract String tag();
        int run(int x) { return fn.applyAsInt(x); }
    }

    public static void main(String[] args) {
        for (Mode m : Mode.values()) {
            System.out.println(m + " run(5)=" + m.run(5) + " run(0)=" + m.run(0) + " tag=" + m.tag());
        }
        Function<Mode, String> f = m -> switch (m) {
            case FAST -> m.tag().toUpperCase();
            case SLOW -> m.tag().toLowerCase();
        };
        for (Mode m : Mode.values()) {
            System.out.println("fn=" + f.apply(m));
        }
    }
}
