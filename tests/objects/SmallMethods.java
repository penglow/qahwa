// Methods that only return a value: in their own arguments, on null, with initializers that run first, and
// reached through many classes.
public class SmallMethods {
    interface Shape {
        int area(int scale);

        default int twice(int x) {
            return x + x;
        }
    }

    static class Square implements Shape {
        final int side;

        Square(int side) {
            this.side = side;
        }

        public int area(int scale) {
            return side * side * scale;
        }
    }

    static class Strip extends Square {
        int length = 7;

        Strip(int side) {
            super(side);
        }

        public int area(int scale) {
            return this.length * side / 3 - scale;
        }
    }

    static class Dot implements Shape {
        public int area(int scale) {
            return 0;
        }
    }

    static class Line implements Shape {
        public int area(int scale) {
            return scale < 0 ? -scale : scale;
        }
    }

    static class Wide implements Shape {
        long size = 1L << 40;

        public int area(int scale) {
            return (int) (size >>> scale);
        }

        public int twice(int x) {
            return x << 1;
        }
    }

    static class Loud {
        static int count = 5;

        static {
            System.out.println("Loud starts");
        }

        static int same(int x) {
            return x;
        }
    }

    static class Link {
        Link next;
        String name;

        Link(String name, Link next) {
            this.name = name;
            this.next = next;
        }

        Link next() {
            return next;
        }

        String name() {
            return name;
        }

        Link self() {
            return this;
        }

        boolean last() {
            return next == null;
        }
    }

    static int larger(int a, int b) {
        return a > b ? a : b;
    }

    static int minus(int a, int b) {
        return a - b;
    }

    static double half(int x) {
        return x;
    }

    static byte cut(int x) {
        return (byte) x;
    }

    static int calls;

    static int note(int x) {
        System.out.print("[" + x + "]");
        calls++;
        return x;
    }

    public static void main(String[] args) {
        System.out.println(larger(larger(1, larger(9, 2)), larger(3, 4)));
        System.out.println(minus(note(1), minus(note(2), minus(note(3), note(4)))));
        System.out.println(half(3) + " " + cut(200));
        Shape[] all = {new Square(3), new Strip(4), new Dot(), new Line(), new Wide()};
        for (Shape s : all) {
            System.out.print(s.area(2) + " " + s.area(-s.area(1)) + " " + s.twice(s.area(3)) + "; ");
        }
        System.out.println();
        System.out.println(calls);
        System.out.println(Loud.same(note(8)));
        Link list = new Link("a", new Link("b", null));
        System.out.println(list.next().self().name() + list.name() + list.last() + list.next().last());
        System.out.println(list.next().next().name());
    }
}
