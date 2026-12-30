// Record patterns in instanceof: typed, var, unnamed, match-all and nested forms (JLS 14.30, 15.20.2).
class RecordPatternBasics {
    record Point(int x, int y) { }

    record Empty() { }

    record Labelled(String name, int score) { }

    record Inner(int v) { }

    record Outer(Inner inner, String tag) { }

    record Box<T>(T value) { }

    static String describe(Object o) {
        if (o instanceof Point(int x, int y)) {
            return "point " + x + "," + y;
        }
        if (o instanceof Labelled(String name, int score) && score > 10) {
            return "high " + name + " " + score;
        }
        if (o instanceof Labelled(var name, var score)) {
            return "low " + name + " " + score;
        }
        if (o instanceof Empty()) {
            return "empty";
        }
        if (o instanceof Outer(Inner(int v), String tag)) {
            return "outer " + v + " " + tag;
        }
        return "other";
    }

    public static void main(String[] args) {
        Object p = new Point(3, 4);
        Object q = new Point(-1, 8);
        Object e = new Empty();
        Object l1 = new Labelled("ada", 20);
        Object l2 = new Labelled("bob", 5);
        Object outer = new Outer(new Inner(9), "tag");
        Object box = new Box<>("text");
        Object nul = null;
        System.out.println(describe(p));
        System.out.println(describe(q));
        System.out.println(describe(e));
        System.out.println(describe(l1));
        System.out.println(describe(l2));
        System.out.println(describe(outer));
        System.out.println(describe(box));
        System.out.println(describe(nul));
        System.out.println(p instanceof Point(int x, int y) ? x * y : -1);
        System.out.println(p instanceof Point(var a, var b) ? a + b : -1);
        System.out.println(p instanceof Point(_, _));
        System.out.println(p instanceof Point(int x, _) ? x : -1);
        System.out.println(p instanceof Point(int _, int _));
        System.out.println(p instanceof Empty());
        System.out.println(e instanceof Empty());
        System.out.println(outer instanceof Outer(Inner(var v), var tag) ? v + tag.length() : -1);
        System.out.println(outer instanceof Outer(Inner(int v), _) ? v : -1);
        System.out.println(outer instanceof Outer(_, _));
        System.out.println(box instanceof Box(String s) ? s.length() : -1);
        System.out.println(box instanceof Box(Object o2) ? o2.toString() : "none");
        System.out.println(box instanceof Box(Integer i) ? i.intValue() : -1);
        System.out.println(p instanceof Point);
        System.out.println(nul instanceof Point);
        System.out.println(null instanceof Point(var a, var b));
        System.out.println(p instanceof Point(var a, var b) && a > 0 && b > 0);
        System.out.println(q instanceof Point(var a, var b) && a > 0);
        java.lang.Record asRecord = new Point(1, 2);
        System.out.println(asRecord instanceof Point(int a, int b) ? a + b : -1);
        Point direct = new Point(7, 8);
        System.out.println(direct instanceof Point(var a, var b) ? a * 10 + b : -1);
        if (p instanceof Point(int x, int y)) {
            System.out.println("bindings " + x + " " + y);
        } else {
            System.out.println("not a point");
        }
        if (q instanceof Point(int x, int y)) {
            System.out.println("bindings " + x + " " + y);
        } else {
            System.out.println("not a point");
        }
    }
}
