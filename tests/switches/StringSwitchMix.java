// String switches with constants, null and guards over Object selectors.
class StringSwitchMix {
    static String constants(String s) {
        return switch (s) {
            case null -> "null";
            case "red" -> "warm";
            case "blue", "cyan" -> "cool";
            case "green" -> "fresh";
            default -> "other:" + s.length();
        };
    }

    static String statement(String s) {
        String result;
        switch (s) {
            case null:
                result = "none";
                break;
            case "a":
                result = "first";
                break;
            default:
                result = "rest " + s;
        }
        return result;
    }

    static String guarded(Object value) {
        return switch (value) {
            case null -> "null";
            case String s when s.isEmpty() -> "empty";
            case String s when s.length() < 3 -> "short:" + s;
            case String s when s.startsWith("x") -> "ex:" + s;
            case String s -> "long:" + s.length();
            case Integer i -> "int:" + i;
            default -> "other";
        };
    }

    public static void main(String[] args) {
        String[] words = { null, "red", "blue", "green", "yellow" };
        for (String word : words) {
            System.out.println(constants(word) + " / " + statement(word));
            System.out.println("  " + guarded(word));
        }
        Object[] others = { 42, true, new char[] { 'a' }, "" };
        for (Object other : others) {
            System.out.println(guarded(other));
        }
        String same = "blue";
        System.out.println("equals case=" + constants(same));
        System.out.println("null statement=" + statement(null));
    }
}
