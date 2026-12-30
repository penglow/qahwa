// Record patterns in switch and instanceof, with nested patterns, var and underscore.
class RecordPatterns {
    record Point(int x, int y) {}
    record Line(Point from, Point to) {}
    record Box(Object value) {}
    record Pair(Object left, Object right) {}

    static String describe(Object value) {
        return switch (value) {
            case null -> "null";
            case Point(int x, int y) -> "point:" + x + "," + y;
            case Line(Point(var x1, var y1), Point(int x2, int y2)) -> "line:" + x1 + "," + y1 + "->" + x2 + "," + y2;
            case Box(String s) -> "box string:" + s.length();
            case Box(Integer i) -> "box int:" + i;
            case Box(Object o) -> "box:" + o;
            case Pair(Point(int x, _), Point(int y, _)) -> "pair:" + x + "-" + y;
            default -> "other";
        };
    }

    static int sumX(Line line) {
        if (line instanceof Line(Point(int x1, int y1), Point(var x2, var y2))) {
            return x1 + x2 + y1 + y2;
        }
        return 0;
    }

    static String matchAll(Box box) {
        if (box instanceof Box(_)) return "any box";
        return "no";
    }

    public static void main(String[] args) {
        Object[] values = {
            null, new Point(1, 2), new Line(new Point(0, 1), new Point(3, 4)),
            new Box("hello"), new Box(7), new Box('c'),
            new Pair(new Point(5, 6), new Point(7, 8)), "plain"
        };
        for (Object value : values) {
            System.out.println(describe(value));
        }
        Line line = new Line(new Point(2, 3), new Point(4, 5));
        System.out.println("sum=" + sumX(line));
        System.out.println("all=" + matchAll(new Box(new Point(1, 1))));
        Point p = new Point(9, 8);
        System.out.println("instanceof=" + (p instanceof Point(int x, int y) && x > y));
    }
}
