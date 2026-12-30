// A preceding Number pattern dominates a later Integer pattern.
class BadDominatedPattern {
    static String label(Object value) {
        return switch (value) {
            case Number n -> "number";
            case Integer i -> "integer";
            default -> "other";
        };
    }
}
