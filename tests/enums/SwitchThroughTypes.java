// Switches over an interface, Object, raw Enum, and type variables bounded by an enum.
class SwitchThroughTypes {
    interface Marker {
        String label();
    }

    enum C implements Marker {
        X {
            public String label() {
                return "x";
            }
        },
        Y {
            public String label() {
                return "y";
            }
        };
    }

    static class Other implements Marker {
        public String label() {
            return "other";
        }
    }

    enum Lazy {
        L1;
        static {
            System.out.println("Lazy init");
        }
    }

    static String fromInterface(Marker m) {
        return switch (m) {
            case C.X -> "X";
            case C.Y -> "Y";
            default -> "other";
        };
    }

    static String fromObject(Object o) {
        return switch (o) {
            case C.X -> "object X";
            default -> "object other";
        };
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    static String fromRaw(Enum e) {
        return switch (e) {
            case C.X -> "raw X";
            case C.Y -> "raw Y";
            default -> "raw other";
        };
    }

    static String qualifiedEnum(C c) {
        return switch (c) {
            case C.X -> "qX";
            case C.Y -> "qY";
        };
    }

    static <T extends Enum<T>> String genericName(T value) {
        return switch (value) {
            default -> value.name();
        };
    }

    static <E extends C> String boundedName(E value) {
        return switch (value) {
            default -> value.name();
        };
    }

    static String lazyOther(Object o) {
        return switch (o) {
            case Lazy.L1 -> "l1";
            default -> "not l1";
        };
    }

    public static void main(String[] args) {
        System.out.println("interface " + fromInterface(C.X) + " " + fromInterface(C.Y) + " "
                + fromInterface(new Other()));
        try {
            System.out.println(fromInterface(null));
        } catch (NullPointerException e) {
            System.out.println("interface null: '" + e.getMessage() + "'");
        }
        System.out.println("object " + fromObject(C.X) + " " + fromObject(C.Y) + " " + fromObject("x"));
        System.out.println("raw " + fromRaw(C.X) + " " + fromRaw(C.Y));
        try {
            System.out.println(fromRaw(null));
        } catch (NullPointerException e) {
            System.out.println("raw null: '" + e.getMessage() + "'");
        }
        System.out.println("qualified " + qualifiedEnum(C.X) + " " + qualifiedEnum(C.Y));
        System.out.println("generic " + genericName(C.X) + " " + genericName(C.Y));
        try {
            System.out.println(genericName(null));
        } catch (NullPointerException e) {
            System.out.println("generic null: '" + e.getMessage() + "'");
        }
        System.out.println("bounded " + boundedName(C.X) + " " + boundedName(C.Y));
        System.out.println("lazy other " + lazyOther("x") + " " + lazyOther(C.Y));
        System.out.println("after lazy switch");
        System.out.println("lazy value " + Lazy.L1);
    }
}
