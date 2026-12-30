// A record accessor that throws makes pattern matching throw an uncaught MatchException.
class UncaughtAccessor {
    sealed interface Shape permits Box, Dot {}
    record Dot(int x) implements Shape {}

    record Box(Object value) implements Shape {
        @Override
        public Object value() {
            throw new IllegalStateException("broken accessor");
        }
    }

    static String size(Shape shape) {
        return switch (shape) {
            case Dot d -> "dot:" + d.x();
            case Box(Object inner) -> "box:" + inner;
        };
    }

    static int count(Shape... shapes) {
        int total = 0;
        for (Shape shape : shapes) {
            total += size(shape).length();
        }
        return total;
    }

    public static void main(String[] args) {
        Shape dot = new Dot(3);
        System.out.println(size(dot));
        System.out.println("count=" + count(dot, new Dot(1)));
        Shape box = new Box("payload");
        System.out.println("before box accessor");
        System.out.println(size(box));
    }
}
