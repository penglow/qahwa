// Guards of type boolean and Boolean, with true, false and side-effect results.
class Guards {
    static String check = "";

    static Boolean boxed(boolean value) {
        check = check + "boxed" + value + ";";
        return Boolean.valueOf(value);
    }

    static boolean plain(boolean value) {
        check = check + "plain" + value + ";";
        return value;
    }

    static String classify(Object value) {
        return switch (value) {
            case Integer i when i > 10 -> "big";
            case Integer i when i < 0 -> "negative";
            case Integer i when i == 0 -> "zero";
            case Integer i -> "small:" + i;
            case String s when s.length() > 2 -> "long string";
            case String s when true -> "short string";
            default -> "other";
        };
    }

    static String withBooleanBox(Object value) {
        return switch (value) {
            case String s when boxed(s.startsWith("a")) -> "starts a:" + s;
            case String s when plain(s.length() == 2) -> "two:" + s;
            default -> "none";
        };
    }

    public static void main(String[] args) {
        Object[] values = { 11, -4, 0, 5, "hello", "hi", true, null };
        for (Object value : values) {
            System.out.println(value + " -> " + classify(value));
        }
        System.out.println(withBooleanBox("abc") + " log=" + check);
        check = "";
        System.out.println(withBooleanBox("xy") + " log=" + check);
        check = "";
        System.out.println(withBooleanBox("zz") + " log=" + check);
        check = "";
        System.out.println("guard is Boolean=" + boxed(true) + " log=" + check);
    }
}
