public class RecordPatternWithInstanceof {
    record Pt(int x, int y) {}
    record Line(Pt start, Pt end) {}
    record Box<T>(T val) {}

    static boolean onAxis(Object o) {
        return o instanceof Pt(int x, int y) && (x == 0 || y == 0);
    }

    static String checkOr(Object o) {
        if (!(o instanceof Line(Pt(int x1, int y1), Pt(int x2, int y2))) || x1 == x2 && y1 == y2) {
            return "degenerate";
        }
        return "len2=" + ((x2 - x1) * (x2 - x1) + (y2 - y1) * (y2 - y1));
    }

    static int inLoop(Object[] items) {
        int i = 0, total = 0;
        while (i < items.length && items[i] instanceof Box(Integer n) && n > 0) {
            total += n;
            i++;
        }
        return total;
    }

    static String nestedAnd(Object o) {
        if (o instanceof Box(Line(Pt(var x1, var y1), var end)) && end instanceof Pt(int x2, int y2) && x1 + x2 == y1 + y2) {
            return "balanced:" + x1 + "," + y1 + "," + x2 + "," + y2;
        }
        return "no";
    }

    public static void main(String[] args) {
        Object[] pts = { new Pt(0, 5), new Pt(3, 0), new Pt(2, 4), null, "pt" };
        for (Object p : pts) System.out.println("axis=" + onAxis(p));

        Object[] lines = {
            new Line(new Pt(0, 0), new Pt(3, 4)),
            new Line(new Pt(1, 1), new Pt(1, 1)),
            new Line(new Pt(1, 1), null),
            null,
            "notline"
        };
        for (Object l : lines) System.out.println("line=" + checkOr(l));

        System.out.println("loop1=" + inLoop(new Object[] { new Box<>(3), new Box<>(4), new Box<>(-1), new Box<>(9) }));
        System.out.println("loop2=" + inLoop(new Object[] { new Box<>(2), new Box<>("x"), new Box<>(5) }));
        System.out.println("loop3=" + inLoop(new Object[] { new Box<>(null), new Box<>(1) }));

        System.out.println("na1=" + nestedAnd(new Box<>(new Line(new Pt(1, 2), new Pt(3, 2)))));
        System.out.println("na2=" + nestedAnd(new Box<>(new Line(new Pt(1, 2), new Pt(3, 4)))));
        System.out.println("na3=" + nestedAnd(new Box<>(new Line(new Pt(1, 2), null))));
    }
}
