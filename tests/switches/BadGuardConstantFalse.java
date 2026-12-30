// A guard cannot be the constant expression false.
class BadGuardConstantFalse {
    static String label(Object value) {
        return switch (value) {
            case String s when false -> "string";
            default -> "other";
        };
    }
}
