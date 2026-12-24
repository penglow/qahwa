// Abstract classes and an interface, called through each of their types.
class AbstractShapes {
    interface Named { String name(); }
    static abstract class Shape implements Named {
        abstract double area();
        public String toString() { return name() + " with area " + area(); }
    }
    static class Circle extends Shape {
        final double r;
        Circle(double r) { this.r = r; }
        double area() { return 3 * r * r; }
        public String name() { return "circle"; }
    }
    static class Box extends Shape {
        final double w, h;
        Box(double w, double h) { this.w = w; this.h = h; }
        double area() { return w * h; }
        public String name() { return "box"; }
    }
    static final class Square extends Box {
        Square(double w) { super(w, w); }
        public String name() { return "square"; }
    }

    public static void main(String[] args) {
        Shape[] all = { new Circle(2), new Box(2, 3), new Square(4) };
        double sum = 0;
        for (Shape s : all) {
            System.out.println(s);
            sum += s.area();
        }
        Named last = all[2];
        System.out.println(last.name() + " " + sum);
    }
}
