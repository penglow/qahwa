// needs class literals
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class ShapeRegistry {
    sealed interface Shape permits Circle, Rect, Compound {
    }

    record Point(double x, double y) {
        Point {
            if (Double.isNaN(x) || Double.isNaN(y)) {
                throw new IllegalArgumentException("point needs numbers");
            }
        }

        Point shift(double dx, double dy) {
            return new Point(x + dx, y + dy);
        }
    }

    record Circle(Point center, double radius) implements Shape {
        Circle {
            if (center == null) {
                throw new IllegalArgumentException("circle needs a center");
            }
            if (radius <= 0) {
                throw new IllegalArgumentException("radius must be positive: " + radius);
            }
        }
    }

    record Rect(Point min, Point max) implements Shape {
        Rect {
            if (min == null || max == null) {
                throw new IllegalArgumentException("rect needs two corners");
            }
            if (max.x() <= min.x() || max.y() <= min.y()) {
                throw new IllegalArgumentException("rect must have positive size");
            }
        }

        double width() {
            return max.x() - min.x();
        }

        double height() {
            return max.y() - min.y();
        }
    }

    record Compound(Shape a, Shape b) implements Shape {
        Compound {
            if (a == null || b == null) {
                throw new IllegalArgumentException("compound needs two shapes");
            }
        }
    }

    static double area(Shape shape) {
        return switch (shape) {
            case null -> 0.0;
            case Circle(Point center, double radius) -> Math.PI * radius * radius;
            case Rect(Point min, Point max) -> (max.x() - min.x()) * (max.y() - min.y());
            case Compound(Shape a, Shape b) -> area(a) + area(b);
        };
    }

    static double perimeter(Shape shape) {
        return switch (shape) {
            case null -> 0.0;
            case Circle(Point center, double radius) -> 2 * Math.PI * radius;
            case Rect(Point min, Point max) -> 2 * ((max.x() - min.x()) + (max.y() - min.y()));
            case Compound(Shape a, Shape b) -> perimeter(a) + perimeter(b);
        };
    }

    static String describe(Shape shape) {
        return switch (shape) {
            case null -> "no shape";
            case Circle(Point(var x, var y), var r) when r >= 10.0 ->
                    String.format("large circle at (%.1f, %.1f) r=%.1f", x, y, r);
            case Circle(Point p, var r) ->
                    String.format("circle at (%.1f, %.1f) r=%.1f", p.x(), p.y(), r);
            case Rect(Point(var x1, var y1), Point(var x2, var y2)) when x2 - x1 == y2 - y1 ->
                    String.format("square %.1f at (%.1f, %.1f)", x2 - x1, x1, y1);
            case Rect(Point min, Point max) ->
                    String.format("rect %.1fx%.1f at (%.1f, %.1f)", max.x() - min.x(), max.y() - min.y(), min.x(), min.y());
            case Compound(Circle c, Rect r) when area(c) > area(r) ->
                    "circle-heavy pair (" + describe(c) + " + " + describe(r) + ")";
            case Compound(Shape a, Shape b) ->
                    "pair (" + describe(a) + " + " + describe(b) + ")";
        };
    }

    static Shape shifted(Shape shape, double dx, double dy) {
        return switch (shape) {
            case Circle(Point center, double radius) -> new Circle(center.shift(dx, dy), radius);
            case Rect(Point min, Point max) -> new Rect(min.shift(dx, dy), max.shift(dx, dy));
            case Compound(Shape a, Shape b) -> new Compound(shifted(a, dx, dy), shifted(b, dx, dy));
            case null -> null;
        };
    }

    public static void main(String[] args) {
        Map<Class<?>, String> labels = new LinkedHashMap<>();
        labels.put(Circle.class, "round");
        labels.put(Rect.class, "boxy");
        labels.put(Compound.class, "combined");

        List<Shape> shapes = new ArrayList<>(List.of(
                new Circle(new Point(0, 0), 2.0),
                new Circle(new Point(3, 4), 12.0),
                new Rect(new Point(1, 1), new Point(6, 6)),
                new Rect(new Point(-2, 0), new Point(4, 3)),
                new Compound(new Circle(new Point(1, 2), 5.0), new Rect(new Point(0, 0), new Point(2, 2))),
                new Compound(new Rect(new Point(1, 1), new Point(4, 5)), new Circle(new Point(9, 9), 1.5))));
        try {
            shapes.add(new Circle(new Point(0, 0), -1));
        } catch (IllegalArgumentException e) {
            System.out.println("rejected shape: " + e.getMessage());
        }
        try {
            shapes.add(new Rect(new Point(2, 2), new Point(2, 5)));
        } catch (IllegalArgumentException e) {
            System.out.println("rejected shape: " + e.getMessage());
        }

        System.out.println("shape interface: " + Shape.class.getSimpleName() + " / " + Shape.class.getName());
        System.out.println("record names: " + Point.class.getSimpleName() + ", " + Circle.class.getSimpleName()
                + ", " + Rect.class.getSimpleName() + ", " + Compound.class.getSimpleName());
        System.out.println("labels: " + labels);

        shapes.sort(Comparator.comparingDouble(ShapeRegistry::area).thenComparing(ShapeRegistry::describe));
        System.out.printf("%-3s %-42s %8s %8s %-9s%n", "no", "description", "area", "perim", "label");
        double totalArea = 0.0;
        double totalPerim = 0.0;
        int index = 1;
        for (Shape shape : shapes) {
            double a = area(shape);
            double p = perimeter(shape);
            totalArea += a;
            totalPerim += p;
            String label = labels.get(shape.getClass());
            System.out.printf("%-3d %-42s %8.2f %8.2f %-9s%n", index++, describe(shape), a, p, label);
        }
        System.out.printf("total area %.2f, total perimeter %.2f%n", totalArea, totalPerim);

        Optional<Shape> biggest = shapes.stream().max(Comparator.comparingDouble(ShapeRegistry::area));
        System.out.println("biggest: " + biggest.map(ShapeRegistry::describe).orElse("none"));
        System.out.println("null shape: " + describe(null) + " area " + area(null));

        Shape moved = shifted(shapes.get(0), 2.5, -1.5);
        System.out.println("moved: " + describe(moved) + " area=" + String.format("%.2f", area(moved)));
        System.out.println("class checks: " + (shapes.get(0).getClass() == Circle.class)
                + " " + (shapes.get(2).getClass() == Rect.class)
                + " " + (shapes.get(4).getClass() == Compound.class)
                + " " + labels.containsKey(shapes.get(0).getClass())
                + " " + (shapes.get(0) instanceof Shape));
        Map<String, Integer> countByLabel = new LinkedHashMap<>();
        for (Shape shape : shapes) {
            countByLabel.merge(labels.get(shape.getClass()), 1, Integer::sum);
        }
        System.out.println("shape kinds: " + countByLabel);
        System.out.println("circle class simple: " + Circle.class.getSimpleName() + ", rect name: " + Rect.class.getName());
    }
}
