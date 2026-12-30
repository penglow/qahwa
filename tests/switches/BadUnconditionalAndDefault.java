// An unconditional pattern and default cannot both be labels of one switch.
class BadUnconditionalAndDefault {
    static String label(String value) {
        return switch (value) {
            case String s -> "string";
            default -> "default";
        };
    }
}
