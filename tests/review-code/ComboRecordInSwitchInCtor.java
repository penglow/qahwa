public class ComboRecordInSwitchInCtor {
    static class Base {
        final String info;
        Base(String info) { this.info = info; }
    }

    static class Derived extends Base {
        final int tag;

        Derived(Object raw, int tag) {
            String computed = switch (raw) {
                case null -> "none";
                case String s -> {
                    record Wrapped(String val, int len) {
                        String fmt() { return val + "#" + len; }
                    }
                    yield new Wrapped(s, s.length()).fmt();
                }
                case Integer n -> {
                    enum Sign { NEG, ZERO, POS }
                    Sign sg = n < 0 ? Sign.NEG : n == 0 ? Sign.ZERO : Sign.POS;
                    yield switch (sg) {
                        case NEG -> "neg:" + n;
                        case ZERO -> "zero";
                        case POS -> "pos:" + n;
                    };
                }
                default -> raw.getClass().getSimpleName();
            };
            super(computed + "@" + tag);
            this.tag = tag;
        }
    }

    public static void main(String[] args) {
        Object[] inputs = { null, "hello", "", -5, 0, 7, 3.14 };
        for (int i = 0; i < inputs.length; i++) {
            Derived d = new Derived(inputs[i], i);
            System.out.println(d.tag + ": " + d.info);
        }
    }
}
