public class EnumInitOrder {
    static final StringBuilder log = new StringBuilder();

    enum Order {
        A(step("argA")),
        B(step("argB")) {
            { log.append("bodyB;"); }
        },
        C(step("argC"));

        static {
            log.append("static1(").append(values().length).append(");");
        }
        static final String AFTER = makeAfter();
        static {
            log.append("static2(").append(AFTER).append(");");
        }

        final String s;
        { log.append("inst(").append(name()).append(");"); }

        Order(String s) {
            log.append("ctor(").append(name()).append(",").append(s).append(");");
            this.s = s;
        }

        static String step(String m) {
            log.append(m).append(";");
            return m;
        }

        static String makeAfter() {
            log.append("makeAfter;");
            return A.name() + "-" + C.name();
        }
    }

    enum ConstOnly {
        X;
        static final int C = 42;
        static { log.append("constOnlyInit;"); }
    }

    public static void main(String[] args) {
        log.append("beforeC;");
        System.out.println("C=" + ConstOnly.C);
        log.append("afterC;");
        Order b = Order.B;
        System.out.println("got=" + b + ":" + b.s);
        System.out.println("after=" + Order.AFTER);
        System.out.println("constX=" + ConstOnly.X);
        System.out.println("log=" + log);
    }
}
