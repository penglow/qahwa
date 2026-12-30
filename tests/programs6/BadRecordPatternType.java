import java.util.ArrayList;
import java.util.List;

public class BadRecordPatternType {
    record Point(int x, int y) {
        Point {
            if (x < -1000 || y < -1000) {
                throw new IllegalArgumentException("point out of range");
            }
        }

        Point shift(int dx, int dy) {
            return new Point(x + dx, y + dy);
        }

        int manhattan() {
            return Math.abs(x) + Math.abs(y);
        }
    }

    record Segment(Point start, Point end) {
        Segment {
            if (start == null || end == null) {
                throw new IllegalArgumentException("segment needs two points");
            }
        }

        int dx() {
            return end.x() - start.x();
        }

        int dy() {
            return end.y() - start.y();
        }
    }

    static String label(Object value) {
        if (value instanceof Segment(Point(String sx, int sy), Point end)) {
            return sx + ":" + sy + " -> " + end;
        }
        if (value instanceof Point(int x, int y)) {
            return x + "," + y;
        }
        return "other";
    }

    static int totalDistance(List<Object> values) {
        int total = 0;
        for (Object value : values) {
            if (value instanceof Segment(Point start, Point end)) {
                total += start.manhattan() + end.manhattan();
            } else if (value instanceof Point p) {
                total += p.manhattan();
            }
        }
        return total;
    }

    public static void main(String[] args) {
        List<Object> values = new ArrayList<>(List.of(
                new Point(3, 4),
                new Segment(new Point(0, 0), new Point(6, 8)),
                new Point(-2, 5),
                new Segment(new Point(1, 2), new Point(2, 1))));
        try {
            values.add(new Point(-2000, 0));
        } catch (IllegalArgumentException e) {
            System.out.println("rejected: " + e.getMessage());
        }
        for (Object value : values) {
            System.out.println("  " + label(value));
        }
        System.out.println("total distance: " + totalDistance(values));
        Segment segment = new Segment(new Point(1, 1), new Point(4, 5));
        System.out.println("segment dx=" + segment.dx() + " dy=" + segment.dy());
        System.out.println("shifted: " + segment.start().shift(2, 2) + " " + segment.end().shift(2, 2));
        System.out.println("count: " + values.size());
    }
}
