// A preceding Integer pattern dominates a later constant 42.
class BadDominatedConstant {
    static String label(Integer value) {
        return switch (value) {
            case Integer i -> "integer";
            case 42 -> "answer";
        };
    }
}
