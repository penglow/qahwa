import java.util.ArrayList;
import java.util.List;

public class BadSealedMissingCase {
    sealed interface Shape permits Circle, Square, Triangle {
    }

    record Circle(int radius) implements Shape {
        Circle {
            if (radius <= 0) {
                throw new IllegalArgumentException("radius must be positive");
            }
        }
    }

    record Square(int side) implements Shape {
        Square {
            if (side <= 0) {
                throw new IllegalArgumentException("side must be positive");
            }
        }
    }

    record Triangle(int base, int height) implements Shape {
        Triangle {
            if (base <= 0 || height <= 0) {
                throw new IllegalArgumentException("triangle dimensions must be positive");
            }
        }
    }

    static String kind(Shape shape) {
        return switch (shape) {
            case Circle(var radius) -> "circle r=" + radius;
            case Square(var side) -> "square s=" + side;
        };
    }

    static int area(Shape shape) {
        return switch (shape) {
            case Circle(var radius) -> 3 * radius * radius;
            case Square(var side) -> side * side;
            case Triangle(var base, var height) -> base * height / 2;
        };
    }

    public static void main(String[] args) {
        List<Shape> shapes = new ArrayList<>(List.of(
                new Circle(4),
                new Square(5),
                new Triangle(6, 3),
                new Circle(2)));
        try {
            shapes.add(new Square(0));
        } catch (IllegalArgumentException e) {
            System.out.println("rejected: " + e.getMessage());
        }
        int total = 0;
        for (Shape shape : shapes) {
            int area = area(shape);
            total += area;
            System.out.println(kind(shape) + " area=" + area);
        }
        System.out.println("total area approximation: " + total);
        System.out.println("shapes: " + shapes.size());
        System.out.println("first kind: " + kind(shapes.get(0)));
        System.out.println("all areas computed");
    }
}
