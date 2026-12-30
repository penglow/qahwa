// The same constant appears twice in one switch block.
class BadDuplicateConstant {
    static String label(int value) {
        return switch (value) {
            case 1 -> "one";
            case 1 -> "again";
            default -> "other";
        };
    }
}
