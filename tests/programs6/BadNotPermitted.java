import java.util.ArrayList;
import java.util.List;

public class BadNotPermitted {
    sealed interface Shape permits Circle, Square {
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

    static class Triangle implements Shape {
        final int base;
        final int height;

        Triangle(int base, int height) {
            if (base <= 0 || height <= 0) {
                throw new IllegalArgumentException("triangle dimensions must be positive");
            }
            this.base = base;
            this.height = height;
        }

        int area() {
            return base * height / 2;
        }

        @Override
        public String toString() {
            return "triangle " + base + "x" + height;
        }
    }

    static String describe(Shape shape) {
        return switch (shape) {
            case Circle(var radius) -> "circle r=" + radius;
            case Square(var side) -> "square s=" + side;
        };
    }

    public static void main(String[] args) {
        List<Shape> shapes = new ArrayList<>(List.of(
                new Circle(3),
                new Square(4),
                new Triangle(6, 5),
                new Circle(2)));
        System.out.println("shapes registered: " + shapes.size());
        for (Shape shape : shapes) {
            System.out.println("  " + describe(shape));
        }
        try {
            new Circle(-1);
        } catch (IllegalArgumentException e) {
            System.out.println("rejected: " + e.getMessage());
        }
        System.out.println("first shape: " + shapes.get(0));
        System.out.println("last shape: " + shapes.get(shapes.size() - 1));
        System.out.println("circles: " + shapes.stream().filter(s -> s instanceof Circle).count());
        System.out.println("squares: " + shapes.stream().filter(s -> s instanceof Square).count());
        System.out.println("all shapes described");
    }
}
