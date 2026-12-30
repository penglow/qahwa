// Two unconditional patterns are both like a default label.
class BadTwoUnconditional {
    static String label(String value) {
        return switch (value) {
            case String a -> "a";
            case String b -> "b";
        };
    }
}
