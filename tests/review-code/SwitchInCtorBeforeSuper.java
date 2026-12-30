public class SwitchInCtorBeforeSuper {
    record Wrap(Object v) {}

    static class Base {
        final String label;
        final int code;

        Base(String label, int code) {
            this.label = label;
            this.code = code;
        }
    }

    static class Sub extends Base {
        final String extra;

        Sub(Object input) {
            String lbl = switch (input) {
                case null -> "null";
                case Wrap(String s) when s.length() > 2 -> "wrap-long:" + s;
                case Wrap(var x) -> "wrap:" + x;
                case Integer i when i > 0 -> "pos:" + i;
                case String s -> "str:" + s;
                default -> "other";
            };
            int c = input instanceof Wrap(Integer n) ? n * 10 : lbl.length();
            super(lbl, c);
            this.extra = lbl + "#" + c;
        }
    }

    static class SubWithLocal extends Base {
        SubWithLocal(Object o) {
            super(
                switch (o) {
                    case null -> "N";
                    default -> "D:" + o;
                },
                o instanceof String s ? s.length() : -1
            );
        }
    }

    static class SubNested extends Base {
        SubNested(Object a, Object b) {
            int k = switch (a) {
                case String s -> s.length();
                case Wrap(Integer i) -> i;
                default -> 0;
            };
            String name = switch (b) {
                case null -> "none";
                default -> b.toString();
            };
            super(name + ":" + k, k);
        }
    }

    public static void main(String[] args) {
        Object[] inputs = { null, new Wrap("hello"), new Wrap("hi"), new Wrap(4), 7, -3, "abc", 1.5 };
        for (Object in : inputs) {
            Sub s = new Sub(in);
            System.out.println(s.extra);
        }
        for (Object in : new Object[] { null, "hello", 99 }) {
            SubWithLocal sl = new SubWithLocal(in);
            System.out.println("sl=" + sl.label + ":" + sl.code);
        }
        SubNested sn1 = new SubNested("abcd", null);
        SubNested sn2 = new SubNested(new Wrap(12), "tag");
        System.out.println("sn1=" + sn1.label + ":" + sn1.code);
        System.out.println("sn2=" + sn2.label + ":" + sn2.code);
    }
}
