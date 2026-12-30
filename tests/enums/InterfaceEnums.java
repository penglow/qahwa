// Enums in interfaces, enum interfaces and sealed interfaces permitting an enum.
class InterfaceEnums {
    interface Greeter {
        default String greet() {
            return "hello " + self();
        }
        String self();
        static String loud(String s) {
            return s.toUpperCase();
        }
    }

    enum Polite implements Greeter {
        ANN {
            public String self() {
                return "ann";
            }
        },
        BOB;
        public String self() {
            return name().toLowerCase();
        }
    }

    sealed interface Kind permits Hue { }

    enum Hue implements Kind {
        RED,
        GREEN,
        BLUE;
    }

    interface Holder {
        int MARK = init("Holder init");
        enum Inside {
            P,
            Q;
            static {
                System.out.println("Inside init");
            }
        }
        static int init(String s) {
            System.out.println(s);
            return 1;
        }
    }

    interface WithDefault {
        int MARK = InterfaceEnums.mark("WithDefault init");
        default String hello() {
            return "default hello";
        }
    }

    enum UsesDefault implements WithDefault {
        X;
        static {
            System.out.println("UsesDefault init");
        }
    }

    static int mark(String s) {
        System.out.println(s);
        return 7;
    }

    public static void main(String[] args) {
        for (Polite p : Polite.values()) {
            System.out.println(p.name() + " " + p.greet());
        }
        System.out.println("static interface method " + Greeter.loud("quiet"));
        System.out.println("sealed kind " + (Hue.RED instanceof Kind) + " " + Hue.values().length);
        for (Hue h : Hue.values()) {
            System.out.println("hue " + h + " ordinal " + h.ordinal());
        }
        System.out.println("inside first " + Holder.Inside.Q);
        System.out.println("holder constant " + Holder.MARK);
        System.out.println("uses default " + UsesDefault.X + " " + UsesDefault.X.hello());
        System.out.println("marks " + WithDefault.MARK + " " + Holder.MARK);
    }
}
