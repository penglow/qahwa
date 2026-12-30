public class SwitchNullBeforeDefault {
    static String testObject(Object o) {
        return switch (o) {
            case null -> "NULL";
            default -> "DEFAULT:" + o;
        };
    }

    static String testObjectStmt(Object o) {
        String r = "unset";
        switch (o) {
            case null -> r = "NULL";
            default -> r = "DEFAULT:" + o;
        }
        return r;
    }

    static String testObjectColon(Object o) {
        switch (o) {
            case null:
                return "NULL";
            default:
                return "DEFAULT:" + o;
        }
    }

    static String testCharSeq(CharSequence cs) {
        return switch (cs) {
            case null -> "NULL";
            default -> "CS:" + cs;
        };
    }

    static String testNullAndDefaultCombined(Object o) {
        return switch (o) {
            case null, default -> "ND:" + o;
        };
    }

    static String testNullAfterDefault(Object o) {
        return switch (o) {
            case String s -> "STR:" + s;
            case null -> "NULL";
            default -> "DEF:" + o;
        };
    }

    static String testOnlyDefault(Object o) {
        try {
            return switch (o) {
                default -> "ONLY:" + o;
            };
        } catch (NullPointerException e) {
            return "NPE";
        }
    }

    public static void main(String[] args) {
        Object[] vals = { null, "hi", 42, new Object().getClass().getName() };
        for (Object v : vals) {
            System.out.println("obj=" + testObject(v));
            System.out.println("stmt=" + testObjectStmt(v));
            System.out.println("colon=" + testObjectColon(v));
            System.out.println("nd=" + testNullAndDefaultCombined(v));
            System.out.println("after=" + testNullAfterDefault(v));
            System.out.println("only=" + testOnlyDefault(v));
        }
        System.out.println("cs1=" + testCharSeq(null));
        System.out.println("cs2=" + testCharSeq("abc"));
        System.out.println("cs3=" + testCharSeq(new StringBuilder("sb")));
    }
}
