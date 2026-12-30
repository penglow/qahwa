// A sealed interface, records as permitted subclasses, and exhaustive tests through instanceof.
sealed interface Shape permits Circle, Rectangle, Square {
    int area();
    String name();
}

record Circle(int radius) implements Shape {
    public int area() { return 3 * radius * radius; }
    public String name() { return "circle:" + radius; }
}

record Rectangle(int width, int height) implements Shape {
    public int area() { return width * height; }
    public String name() { return "rect:" + width + "x" + height; }
}

final class Square implements Shape {
    private final int side;
    Square(int side) { this.side = side; }
    public int area() { return side * side; }
    public String name() { return "square:" + side; }
    int side() { return side; }
}

class ShapeSealed {
    static String describe(Shape shape) {
        if (shape instanceof Circle circle) {
            return "round " + circle.radius();
        } else if (shape instanceof Rectangle rect) {
            return "wide " + rect.width() + " high " + rect.height();
        } else if (shape instanceof Square square) {
            return "even " + square.side();
        }
        return "shape";
    }

    static int total(Shape... shapes) {
        int sum = 0;
        for (Shape shape : shapes) {
            sum += shape.area();
        }
        return sum;
    }

    public static void main(String[] args) {
        Shape[] all = { new Circle(2), new Rectangle(3, 4), new Square(5), new Circle(1) };
        for (Shape shape : all) {
            System.out.println(shape.name() + " area=" + shape.area() + " " + describe(shape));
        }
        System.out.println("total=" + total(all));
        Shape first = all[0];
        Circle circle = (Circle) first;
        System.out.println("cast radius=" + circle.radius());
        System.out.println("circle is shape=" + (circle instanceof Shape));
        System.out.println("last is square=" + (all[2] instanceof Square));
        System.out.println("last is rectangle=" + (all[2] instanceof Rectangle));
    }
}
