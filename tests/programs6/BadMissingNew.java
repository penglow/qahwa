import java.util.ArrayList;
import java.util.List;

public class BadMissingNew {
    enum Axis {
        HORIZONTAL("h"),
        VERTICAL("v");

        final String code;

        Axis(String code) {
            this.code = code;
        }

        String describe() {
            return name().toLowerCase() + "(" + code + ")";
        }
    }

    record Point(int x, int y) {
        Point {
            if (x < 0 || y < 0) {
                throw new IllegalArgumentException("negative coordinate");
            }
        }

        Point add(Point other) {
            return new Point(x + other.x, y + other.y);
        }

        String render() {
            return "(" + x + ", " + y + ")";
        }
    }

    record Marker(String label, Point at, Axis axis) {
        Marker {
            if (label == null || label.isBlank()) {
                throw new IllegalArgumentException("label required");
            }
        }

        String render() {
            return label + "@" + at.render() + " along " + axis.describe();
        }
    }

    static Point origin() {
        Point p = Point(0, 0);
        return p;
    }

    static List<Point> corners(int width, int height) {
        List<Point> points = new ArrayList<>();
        points.add(new Point(0, 0));
        points.add(new Point(width, 0));
        points.add(new Point(width, height));
        points.add(new Point(0, height));
        return points;
    }

    public static void main(String[] args) {
        Point base = origin();
        System.out.println("origin: " + base.render());
        for (Point corner : corners(4, 3)) {
            System.out.println("  corner " + corner.render() + " moved " + corner.add(base).render());
        }
        Marker marker = new Marker("harbor", new Point(2, 2), Axis.HORIZONTAL);
        System.out.println("marker: " + marker.render());
        try {
            new Point(-1, 2);
        } catch (IllegalArgumentException e) {
            System.out.println("rejected: " + e.getMessage());
        }
        System.out.println("axes: " + List.of(Axis.values()));
        System.out.println("valueOf compare: " + Axis.valueOf("VERTICAL").compareTo(Axis.HORIZONTAL));
        System.out.println("point count: " + corners(10, 10).size());
    }
}
