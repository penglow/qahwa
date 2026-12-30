import java.util.ArrayList;
import java.util.List;

public class CrashShapeArea {
    sealed interface Shape permits Circle, Rect, Compound {
    }

    record Point(double x, double y) {
    }

    record Circle(Point center, double radius) implements Shape {
        Circle {
            if (center == null) {
                throw new IllegalArgumentException("center required");
            }
        }
    }

    record Rect(Point min, Point max) implements Shape {
        Rect {
            if (min == null || max == null) {
                throw new IllegalArgumentException("corners required");
            }
        }
    }

    record Compound(Shape a, Shape b) implements Shape {
    }

    static class InvalidShapeException extends RuntimeException {
        InvalidShapeException(String message) {
            super(message);
        }
    }

    static double area(Shape shape) {
        return switch (shape) {
            case Circle(var center, var radius) when radius > 0 -> Math.PI * radius * radius;
            case Circle(var center, var radius) ->
                    throw new InvalidShapeException("circle radius must be positive: " + radius);
            case Rect(var min, var max) when max.x() > min.x() && max.y() > min.y() ->
                    (max.x() - min.x()) * (max.y() - min.y());
            case Rect(var min, var max) ->
                    throw new InvalidShapeException("rect must have positive width and height");
            case Compound(Shape a, Shape b) -> {
                if (a == null || b == null) {
                    throw new InvalidShapeException("compound has a missing part");
                }
                yield area(a) + area(b);
            }
        };
    }

    static String kind(Shape shape) {
        return switch (shape) {
            case null -> "none";
            case Circle(var center, var radius) when radius >= 10 -> "big circle";
            case Circle c -> "circle";
            case Rect(var min, var max) when max.x() - min.x() == max.y() - min.y() -> "square";
            case Rect r -> "rectangle";
            case Compound(Shape a, Shape b) -> "compound of " + kind(a) + " and " + kind(b);
        };
    }

    static double totalArea(List<Shape> shapes) {
        double total = 0.0;
        for (Shape shape : shapes) {
            double part = area(shape);
            System.out.printf("  %-35s %8.2f%n", kind(shape), part);
            total += part;
        }
        return total;
    }

    public static void main(String[] args) {
        List<Shape> shapes = new ArrayList<>(List.of(
                new Circle(new Point(0, 0), 2.0),
                new Rect(new Point(1, 1), new Point(4, 5)),
                new Rect(new Point(-2, -2), new Point(2, 2)),
                new Compound(new Circle(new Point(3, 3), 1.5), new Rect(new Point(0, 0), new Point(2, 1))),
                new Circle(new Point(5, 5), 12.0)));
        System.out.println("shape types: Shape, Circle, Rect");
        System.out.println("summer collection:");
        double firstTotal = totalArea(shapes);
        System.out.printf("summer total %.2f%n", firstTotal);
        shapes.add(new Compound(new Circle(new Point(1, 1), 0.5), new Rect(new Point(0, 0), new Point(3, 3))));
        System.out.println("autumn collection:");
        double secondTotal = totalArea(shapes);
        System.out.printf("autumn total %.2f%n", secondTotal);
        System.out.println("null kind: " + kind(null));
        shapes.add(new Circle(new Point(2, 2), -3.0));
        System.out.println("checking the new circle");
        double brokenTotal = totalArea(shapes);
        System.out.printf("broken total %.2f%n", brokenTotal);
    }
}
