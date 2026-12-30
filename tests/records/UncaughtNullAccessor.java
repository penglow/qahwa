// The helpful NullPointerException message when an accessor returns null: p.name().length()
// (JLS 8.10.3, 15.7.5).
class UncaughtNullAccessor {
    record Point(String name, int x, int y) {
        String label() {
            return name == null ? "unnamed" : name;
        }

        int sum() {
            return x + y;
        }
    }

    static int nameLength(Point p) {
        return p.name().length();
    }

    static Point make(String name, int x, int y) {
        return new Point(name, x, y);
    }

    public static void main(String[] args) {
        Point a = make("alpha", 1, 2);
        Point b = make("beta", 3, 4);
        System.out.println(a);
        System.out.println(b);
        System.out.println(a.label() + " " + b.label());
        System.out.println(a.sum() + b.sum());
        System.out.println(a.equals(make("alpha", 1, 2)));
        System.out.println(a.hashCode() == make("alpha", 1, 2).hashCode());
        System.out.println(nameLength(a));
        System.out.println(make(null, 0, 0).label());
        System.out.println("about to call name() on an unnamed point");
        System.out.println(nameLength(make(null, 5, 6)));
        System.out.println("not reached");
    }
}
