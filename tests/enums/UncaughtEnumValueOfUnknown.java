// Enum.valueOf with an unknown name for a nested enum.
class UncaughtEnumValueOfUnknown {
    enum Shape {
        CIRCLE(1),
        SQUARE(4),
        TRIANGLE(3);

        final int sides;

        Shape(int sides) {
            this.sides = sides;
        }

        int perimeter(int side) {
            return sides * side;
        }
    }

    static void show(Shape s) {
        System.out.println(s.name() + " sides=" + s.sides + " perimeter=" + s.perimeter(5));
    }

    public static void main(String[] args) {
        System.out.println("shapes " + Shape.values().length);
        for (Shape s : Shape.values()) {
            show(s);
        }
        Shape circle = Enum.valueOf(Shape.class, "CIRCLE");
        System.out.println("looked up " + circle + " " + (circle == Shape.CIRCLE));
        System.out.println("ordinal " + Shape.SQUARE.ordinal() + " " + Shape.TRIANGLE.ordinal());
        System.out.println("compare " + Shape.CIRCLE.compareTo(Shape.TRIANGLE));
        System.out.println("via Enum.valueOf");
        System.out.println(Enum.valueOf(Shape.class, "TRIANGLE"));
        System.out.println(Enum.valueOf(Shape.class, "HEXAGON"));
    }
}
