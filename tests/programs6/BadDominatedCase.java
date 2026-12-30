import java.util.ArrayList;
import java.util.List;

public class BadDominatedCase {
    sealed interface Shape permits Circle, Rect {
    }

    record Circle(int radius) implements Shape {
        Circle {
            if (radius <= 0) {
                throw new IllegalArgumentException("radius must be positive");
            }
        }
    }

    record Rect(int width, int height) implements Shape {
        Rect {
            if (width <= 0 || height <= 0) {
                throw new IllegalArgumentException("rect sides must be positive");
            }
        }
    }

    record Labeled(String label, Shape shape) {
        Labeled {
            if (label == null || label.isBlank()) {
                throw new IllegalArgumentException("label required");
            }
            if (shape == null) {
                throw new IllegalArgumentException("shape required");
            }
        }
    }

    static String describe(Object value) {
        return switch (value) {
            case Shape shape -> "shape with area " + area(shape);
            case Circle circle -> "circle " + circle.radius();
            case Labeled(var label, var shape) -> label + ": " + describe(shape);
            default -> "unknown value";
        };
    }

    static int area(Shape shape) {
        return switch (shape) {
            case Circle(var radius) -> 3 * radius * radius;
            case Rect(var width, var height) -> width * height;
        };
    }

    public static void main(String[] args) {
        List<Object> values = new ArrayList<>(List.of(
                new Circle(2),
                new Rect(3, 4),
                new Labeled("round", new Circle(5)),
                new Labeled("box", new Rect(2, 6)),
                "plain text"));
        try {
            values.add(new Rect(0, 1));
        } catch (IllegalArgumentException e) {
            System.out.println("rejected: " + e.getMessage());
        }
        for (Object value : values) {
            System.out.println("  " + describe(value));
        }
        System.out.println("total values: " + values.size());
        System.out.println("first: " + describe(values.get(0)));
        System.out.println("last: " + describe(values.get(values.size() - 1)));
        System.out.println("shapes: " + values.stream().filter(v -> v instanceof Shape).count());
        System.out.println("labels: " + values.stream().filter(v -> v instanceof Labeled).count());
        System.out.println("plain: " + describe("another text"));
    }
}
