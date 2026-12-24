// Uses: abstract class, inheritance, super, polymorphism, Math
public class Shapes {
    static abstract class Shape {
        abstract double area();
        String name() { return "shape"; }
        public String toString() { return name() + " " + String.format("%.3f", area()); }
    }
    static class Circle extends Shape {
        double r;
        Circle(double r) { this.r = r; }
        double area() { return Math.PI * r * r; }
        String name() { return "circle"; }
    }
    static class Rect extends Shape {
        double w, h;
        Rect(double w, double h) { this.w = w; this.h = h; }
        double area() { return w * h; }
        String name() { return "rect"; }
    }
    static class Square extends Rect {
        Square(double s) { super(s, s); }
        String name() { return "square/" + super.name(); }
    }
    public static void main(String[] args) {
        Shape[] all = { new Circle(1.5), new Rect(2, 3.5), new Square(4) };
        double total = 0;
        for (Shape s : all) {
            System.out.println(s);
            total += s.area();
        }
        System.out.println("total=" + total);
        System.out.println(all[2] instanceof Rect);
    }
}
