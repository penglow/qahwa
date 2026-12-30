// Nested sealed interfaces and classes, including private permitted implementations.
class NestedSealed {
    sealed interface Shape permits Dot, Line {}
    private record Dot(int x, int y) implements Shape {}
    private static final class Line implements Shape {
        final Dot a;
        final Dot b;
        Line(Dot a, Dot b) { this.a = a; this.b = b; }
    }

    sealed static abstract class Unit permits Meter, Step {}
    private static final class Meter extends Unit {
        final int value;
        Meter(int value) { this.value = value; }
    }
    private static final class Step extends Unit {
        final int count;
        Step(int count) { this.count = count; }
    }

    static String describe(Shape shape) {
        if (shape instanceof Dot dot) return "dot " + dot.x() + "," + dot.y();
        if (shape instanceof Line line) return "line " + line.a.x() + "," + line.a.y() + " -> " + line.b.x() + "," + line.b.y();
        return "shape";
    }

    static int meters(Unit unit) {
        if (unit instanceof Meter meter) return meter.value;
        if (unit instanceof Step step) return step.count * 2;
        return 0;
    }

    public static void main(String[] args) {
        Shape dot = new Dot(1, 2);
        Shape line = new Line(new Dot(0, 0), new Dot(3, 4));
        Shape[] shapes = { dot, line, new Dot(5, 6) };
        for (Shape shape : shapes) {
            System.out.println(shape.getClass().getSimpleName() + " " + describe(shape));
        }
        Unit[] units = { new Meter(10), new Step(7), new Meter(3) };
        int total = 0;
        for (Unit unit : units) {
            int m = meters(unit);
            total += m;
            System.out.println(unit.getClass().getSimpleName() + " meters=" + m);
        }
        System.out.println("total=" + total);
        Line cast = (Line) line;
        System.out.println("cast line=" + cast.a.x() + "," + cast.b.y());
        System.out.println("dot is Line=" + (dot instanceof Line));
        System.out.println("unit is Meter=" + (units[1] instanceof Meter));
    }
}
