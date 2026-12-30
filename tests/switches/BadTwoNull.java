// The same switch block has two null labels.
class BadTwoNull {
    static String label(Object value) {
        return switch (value) {
            case null -> "first";
            case null -> "second";
            default -> "other";
        };
    }
}
