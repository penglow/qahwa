// What null does in each switch form, caught and printed.
class NullCases {
    enum Kind { ONE, TWO }

    static String handlesNull(Object o) {
        return switch (o) {
            case null -> "null";
            case String s -> "string:" + s;
            default -> "other";
        };
    }

    static String nullDefault(Object o) {
        return switch (o) {
            case null, default -> "null-or-default";
        };
    }

    static String defaultDoesNotHandle(Object o) {
        return switch (o) {
            case String s -> "string";
            default -> "default";
        };
    }

    static String integerSwitch(Integer value) {
        return switch (value) {
            case 1 -> "one";
            default -> "other";
        };
    }

    static String enumSwitch(Kind kind) {
        return switch (kind) {
            case ONE -> "one";
            case TWO -> "two";
        };
    }

    static String stringSwitch(String text) {
        return switch (text) {
            case "a" -> "a";
            default -> "other";
        };
    }

    public static void main(String[] args) {
        System.out.println("handled=" + handlesNull(null));
        System.out.println("nullDefault=" + nullDefault(null));
        try {
            defaultDoesNotHandle(null);
        } catch (NullPointerException e) {
            System.out.println("default NPE msg=" + e.getMessage());
        }
        Integer box = null;
        try {
            integerSwitch(box);
        } catch (NullPointerException e) {
            System.out.println("integer NPE " + e.getClass().getSimpleName() + " " + e.getMessage());
        }
        Kind kind = null;
        try {
            enumSwitch(kind);
        } catch (NullPointerException e) {
            System.out.println("enum NPE " + e.getClass().getSimpleName() + " " + e.getMessage());
        }
        String text = null;
        try {
            stringSwitch(text);
        } catch (NullPointerException e) {
            System.out.println("string NPE " + e.getClass().getSimpleName());
        }
        Kind nullKind = null;
        String viaNull = switch (nullKind) {
            case null -> "caught null enum";
            case ONE -> "one";
            case TWO -> "two";
        };
        System.out.println(viaNull);
    }
}
