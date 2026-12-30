// A guard that is the constant true still counts as unguarded for dominance.
class BadWhenTrueDominated {
    static String label(Object value) {
        return switch (value) {
            case Number n when true -> "first";
            case Integer i -> "second";
            default -> "other";
        };
    }
}
