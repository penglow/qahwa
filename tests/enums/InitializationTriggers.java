// Which operations initialize an enum class (JLS 12.4.1).
class InitializationTriggers {
    interface Holder {
        int MARK = init("Holder.MARK");
        enum Nested {
            X;
            static {
                System.out.println("Holder.Nested init");
            }
        }
        static int init(String s) {
            System.out.println(s);
            return 1;
        }
    }

    enum ForClass { X; static { System.out.println("ForClass init"); } }
    enum ForArray { X; static { System.out.println("ForArray init"); } }
    enum ForConst { X; static final int K = 5; static { System.out.println("ForConst init"); } }
    enum ForValues { X, Y; static { System.out.println("ForValues init"); } }
    enum ForConstant { X; static { System.out.println("ForConstant init"); } }
    enum ForSwitchNull { X; static { System.out.println("ForSwitchNull init"); } }
    enum ForSwitchConst { X; static { System.out.println("ForSwitchConst init"); } }
    enum ForMethodRef { X; static { System.out.println("ForMethodRef init"); } }
    enum ForValueOf { X; static { System.out.println("ForValueOf init"); } }
    enum ForEnumValueOf { X; static { System.out.println("ForEnumValueOf init"); } }
    enum ForStaticMethod {
        X;
        static { System.out.println("ForStaticMethod init"); }
        static String ping() { return "pong"; }
    }
    enum ForEnumConstants { X, Y; static { System.out.println("ForEnumConstants init"); } }

    public static void main(String[] args) {
        System.out.println("1 class literal " + (ForClass.class == ForClass.class));
        System.out.println("2 array " + new ForArray[2].length);
        System.out.println("3 constant variable " + ForConst.K);
        System.out.println("4 values " + ForValues.values().length);
        System.out.println("5 constant " + ForConstant.X);
        try {
            ForSwitchNull v = null;
            switch (v) {
                case X -> System.out.println("bad");
            }
        } catch (NullPointerException e) {
            System.out.println("6 null switch threw " + e.getClass().getSimpleName());
        }
        switch (ForSwitchConst.X) {
            case X -> System.out.println("7 switch constant");
        }
        java.util.function.Supplier<ForMethodRef[]> supplier = ForMethodRef::values;
        System.out.println("8 method reference made");
        System.out.println("9 method reference called " + supplier.get().length);
        System.out.println("10 valueOf " + ForValueOf.valueOf("X"));
        System.out.println("11 static method " + ForStaticMethod.ping());
        System.out.println("12 Enum.valueOf " + Enum.valueOf(ForEnumValueOf.class, "X"));
        System.out.println("13 getEnumConstants " + ForEnumConstants.class.getEnumConstants().length);
        System.out.println("14 nested enum " + Holder.Nested.X);
        System.out.println("15 holder constant " + Holder.MARK);
    }
}
