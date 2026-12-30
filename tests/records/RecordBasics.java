// The basic shape of a record: components, accessors, fields, toString, equals and hashCode (JLS 8.10).
class RecordBasics {
    record Point(int x, int y) { }

    record Empty() { }

    record Box<T>(T value) { }

    record Varargs(String name, int... values) { }

    record WithMembers(int a, String b) {
        static int made = 0;
        static final String PREFIX = "W";

        WithMembers {
            made++;
        }

        int doubled() {
            return a * 2;
        }

        static int count() {
            return made;
        }
    }

    public static void main(String[] args) {
        Point p = new Point(3, 4);
        Point q = new Point(3, 4);
        Point r = new Point(4, 3);
        System.out.println(p);
        System.out.println(p.x() + "," + p.y());
        System.out.println(p.equals(q));
        System.out.println(p.equals(r));
        System.out.println(p.equals(null));
        System.out.println(p.equals("point"));
        System.out.println(p.hashCode() == q.hashCode());
        System.out.println(p.hashCode());
        System.out.println(new Empty());
        System.out.println(new Empty().equals(new Empty()));
        System.out.println(new Empty().hashCode());
        Box<String> bs = new Box<>("text");
        Box<Integer> bi = new Box<>(7);
        System.out.println(bs + " " + bi);
        System.out.println(bs.value() + " " + (bi.value() + 1));
        System.out.println(bs.equals(new Box<>("text")));
        System.out.println(bs.equals(bi));
        Varargs v0 = new Varargs("none");
        Varargs v3 = new Varargs("three", 1, 2, 3);
        System.out.println(v0.name() + " " + v0.values().length);
        System.out.println(v3.name() + " " + v3.values().length + " " + v3.values()[2]);
        System.out.println(v3.name() + " " + v3.values().length);
        WithMembers w1 = new WithMembers(5, "five");
        WithMembers w2 = new WithMembers(6, "six");
        System.out.println(w1 + " doubled=" + w1.doubled());
        System.out.println(w2 + " doubled=" + w2.doubled());
        System.out.println(WithMembers.PREFIX + WithMembers.count());
        Point[] points = { p, q, r };
        for (Point each : points) {
            System.out.println(each + " -> " + each.hashCode());
        }
        Object[] objects = { p, new Empty(), bs, new Point(0, 0) };
        for (Object o : objects) {
            System.out.println(o.getClass().getSimpleName() + " " + o);
        }
    }
}
