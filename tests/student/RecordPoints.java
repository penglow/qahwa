// Uses: records, compact constructor, equals, hashCode, HashSet
import java.util.*;
public class RecordPoints {
    record Point(int x, int y) {
        Point {
            if (x < 0) throw new IllegalArgumentException("negative x");
        }
        int manhattan(Point o) { return Math.abs(x - o.x) + Math.abs(y - o.y()); }
    }
    public static void main(String[] args) {
        Point a = new Point(1, 2), b = new Point(1, 2), c = new Point(4, -2);
        System.out.println(a);
        System.out.println(a.equals(b) + " " + (a == b));
        System.out.println(a.manhattan(c));
        Set<Point> set = new HashSet<>();
        set.add(a);
        set.add(b);
        set.add(c);
        System.out.println(set.size() + " " + set.contains(new Point(4, -2)));
        try {
            new Point(-1, 0);
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
    }
}
