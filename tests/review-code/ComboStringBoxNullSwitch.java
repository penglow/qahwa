public class ComboStringBoxNullSwitch {
    static String strSwitch(String s) {
        return switch (s) {
            case null -> "NULL";
            case "Ea", "FB" -> "COLL:" + s;
            case "" -> "EMPTY";
            case "a" -> "A";
            default -> "DEF:" + s;
        };
    }

    static String strSwitchNoNull(String s) {
        try {
            return switch (s) {
                case "x" -> "X";
                case "y" -> "Y";
                default -> "D";
            };
        } catch (NullPointerException e) {
            return "NPE:" + e.getMessage();
        }
    }

    static String strSwitchEmpty(String s) {
        return switch (s) {
            case null -> "N";
            default -> "D:" + s;
        };
    }

    static String strSwitchOnlyDefault(String s) {
        try {
            return switch (s) {
                default -> "D:" + s;
            };
        } catch (NullPointerException e) {
            return "NPE";
        }
    }

    static String strSwitchNullDefault(String s) {
        return switch (s) {
            case null, default -> "ND:" + s;
        };
    }

    public static void main(String[] args) {
        String[] vals = { null, "", "a", "Ea", "FB", "x", "z" };
        for (String v : vals) {
            System.out.println(v + " | " + strSwitch(v) + " | " + strSwitchNoNull(v)
                + " | " + strSwitchEmpty(v) + " | " + strSwitchOnlyDefault(v) + " | " + strSwitchNullDefault(v));
        }
    }
}
