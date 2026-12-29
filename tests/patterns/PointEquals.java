// Pattern variables in the usual equals method form (JLS 6.3.1.1, 15.20.2).
class PointEquals {
    static class Point {
        final int x, y;
        Point(int x, int y) {
            this.x = x;
            this.y = y;
        }
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            return o instanceof Point p && p.x == x && p.y == y;
        }
        public int hashCode() {
            return x * 31 + y;
        }
    }

    static class Point3 extends Point {
        final int z;
        Point3(int x, int y, int z) {
            super(x, y);
            this.z = z;
        }
        public boolean equals(Object o) {
            return o instanceof Point3 p && p.x == x && p.y == y && p.z == z;
        }
        public int hashCode() {
            return super.hashCode() * 31 + z;
        }
    }

    static class Label {
        final String text;
        Label(String text) {
            this.text = text;
        }
        public boolean equals(Object o) {
            return o instanceof Label l && l.text.equals(text);
        }
        public int hashCode() {
            return text.hashCode();
        }
    }

    static class Label2 extends Label {
        Label2(String text) {
            super(text);
        }
        public boolean equals(Object o) {
            return o instanceof Label2 l && l.text.equals(text);
        }
    }

    public static void main(String[] args) {
        Point a = new Point(1, 2);
        Point b = new Point(1, 2);
        Point c = new Point(2, 1);
        System.out.println(a.equals(a));
        System.out.println(a.equals(b));
        System.out.println(a.equals(c));
        System.out.println(a.equals(null));
        System.out.println(a.equals("point"));
        Point3 d = new Point3(1, 2, 3);
        Point3 e = new Point3(1, 2, 3);
        Point3 f = new Point3(1, 2, 4);
        System.out.println(d.equals(e));
        System.out.println(d.equals(f));
        System.out.println(d.equals(b));
        Label l = new Label("name");
        System.out.println(l.equals(new Label("name")));
        System.out.println(l.equals(new Label("other")));
        System.out.println(l.equals(new Label2("name")));
        System.out.println(new Label2("name").equals(l));
        System.out.println(l.hashCode() == new Label("name").hashCode());
        System.out.println(a.hashCode() == b.hashCode());
    }
}
