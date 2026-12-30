// A pattern for the enum type dominates a later enum constant.
enum Color { RED, GREEN, BLUE }

class BadDominatedEnum {
    static String label(Color color) {
        return switch (color) {
            case Color c -> "color";
            case RED -> "red";
        };
    }
}
