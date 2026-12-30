public class SwitchNullConstAndOrder {
    sealed interface S permits R {}
    record R(int x) implements S {}

    static String arrSwitch(int[] a) {
        return switch (a) {
            case null -> "NULL";
            default -> "LEN:" + a.length;
        };
    }

    static String objArrSwitch(Object[] a) {
        return switch (a) {
            case null -> "NULL";
            default -> "OLEN:" + a.length;
        };
    }

    static String recSwitch(R r) {
        return switch (r) {
            case null -> "NULL";
            default -> "R:" + r.x();
        };
    }

    static String sealedSwitch(S s) {
        return switch (s) {
            case null -> "NULL";
            default -> "S:" + s;
        };
    }

    static String throwSwitch(Throwable t) {
        return switch (t) {
            case null -> "NULL";
            default -> "T:" + t.getMessage();
        };
    }

    static String stmtNullDefault(Object o) {
        switch (o) {
            case null -> { return "N"; }
            default -> { return "D:" + o; }
        }
    }

    static String stmtColonNullDefault(Object o) {
        String r;
        switch (o) {
            case null: r = "N"; break;
            default: r = "D:" + o; break;
        }
        return r;
    }

    public static void main(String[] args) {
        System.out.println(arrSwitch(null) + "," + arrSwitch(new int[3]));
        System.out.println(objArrSwitch(null) + "," + objArrSwitch(new Object[2]));
        System.out.println(recSwitch(null) + "," + recSwitch(new R(5)));
        System.out.println(sealedSwitch(null) + "," + sealedSwitch(new R(6)));
        System.out.println(throwSwitch(null) + "," + throwSwitch(new RuntimeException("boom")));
        System.out.println(stmtNullDefault(null) + "," + stmtNullDefault("hi"));
        System.out.println(stmtColonNullDefault(null) + "," + stmtColonNullDefault(42));
    }
}
