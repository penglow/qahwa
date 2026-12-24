// What every class has from Object. The hidden hash is not printed, because it differs in each run.
class ObjectMethods {
    static class Point {
        final int x, y;
        Point(int x, int y) { this.x = x; this.y = y; }
        public boolean equals(Object o) {
            if (!(o instanceof Point)) return false;
            Point p = (Point) o;
            return x == p.x && y == p.y;
        }
        public int hashCode() { return 31 * x + y; }
    }

    public static void main(String[] args) {
        Object a = new Object();
        Object b = new Object();
        System.out.println(a.equals(a) + " " + a.equals(b) + " " + a.equals(null));
        System.out.println(a.hashCode() == a.hashCode());
        Point p = new Point(1, 2);
        Object q = new Point(1, 2);
        System.out.println(p.equals(q) + " " + (p == q) + " " + q.hashCode());
        System.out.println(q);
        System.out.println(p.toString().equals("ObjectMethods$Point@21"));
        String s = a.toString();
        System.out.println(s.startsWith("java.lang.Object@"));
    }
}
