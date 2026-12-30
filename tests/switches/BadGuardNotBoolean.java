// A guard expression must have type boolean or Boolean.
class BadGuardNotBoolean {
    static String label(Object value) {
        return switch (value) {
            case String s when 1 -> "string";
            default -> "other";
        };
    }
}
