// valueOf with a name that is not a constant (JLS 8.9.3).
enum UncaughtColor {
    RED {
        public String toString() {
            return "red";
        }
    },
    GREEN,
    BLUE;

    String code() {
        return name().substring(0, 1) + ordinal();
    }
}
class UncaughtValueOfUnknown {
    static String describe(UncaughtColor c) {
        return c.name() + "=" + c + "(" + c.code() + ")";
    }
    public static void main(String[] args) {
        System.out.println("count " + UncaughtColor.values().length);
        for (UncaughtColor c : UncaughtColor.values()) {
            System.out.println(describe(c));
        }
        UncaughtColor red = UncaughtColor.valueOf("RED");
        System.out.println("found " + describe(red) + " same=" + (red == UncaughtColor.RED));
        System.out.println("compare " + UncaughtColor.RED.compareTo(UncaughtColor.BLUE));
        System.out.println("lookup GREEN " + UncaughtColor.valueOf("GREEN"));
        System.out.println("lookup BLUE " + UncaughtColor.valueOf("BLUE"));
        System.out.println("looking up VIOLET");
        System.out.println(UncaughtColor.valueOf("VIOLET"));
    }
}
