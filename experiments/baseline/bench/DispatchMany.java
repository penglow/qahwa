// Virtual and interface calls that reach many classes, and instanceof.
public class DispatchMany {
    interface Shape {
        int area();
    }

    interface Named {
        int id();
    }

    abstract static class Base implements Shape, Named {
        final int side;

        Base(int side) {
            this.side = side;
        }

        abstract int edges();

        @Override
        public int id() {
            return side & 7;
        }
    }

    static class Square extends Base {
        Square(int side) { super(side); }
        @Override public int area() { return side * side; }
        @Override int edges() { return 4; }
    }

    static class Triangle extends Base {
        Triangle(int side) { super(side); }
        @Override public int area() { return side * side / 2; }
        @Override int edges() { return 3; }
    }

    static class Line extends Base {
        Line(int side) { super(side); }
        @Override public int area() { return 0; }
        @Override int edges() { return 1; }
        @Override public int id() { return 9; }
    }

    static class Hexagon extends Base {
        Hexagon(int side) { super(side); }
        @Override public int area() { return side * side * 5 / 2; }
        @Override int edges() { return 6; }
    }

    static class Cube extends Square {
        Cube(int side) { super(side); }
        @Override public int area() { return 6 * super.area(); }
        @Override int edges() { return 12; }
    }

    public static void main(String[] args) {
        Base[] shapes = new Base[1000];
        for (int i = 0; i < shapes.length; i++) {
            shapes[i] = switch ((i * 7 + i / 3) % 5) {
                case 0 -> new Square(i);
                case 1 -> new Triangle(i);
                case 2 -> new Line(i);
                case 3 -> new Hexagon(i);
                default -> new Cube(i);
            };
        }
        long sum = 0;
        for (int round = 0; round < 8000; round++) {
            for (Base base : shapes) {
                Shape shape = base;
                Named named = base;
                sum += shape.area() + base.edges() + named.id();
                if (base instanceof Square) sum ^= round;
            }
        }
        System.out.println(sum);
    }
}
