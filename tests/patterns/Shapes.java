// Chains of else-if over a Shape hierarchy, like a visitor (JLS 6.3.2.2, 15.20.2).
class Shapes {
    interface Shape {
    }

    static class Circle implements Shape {
        final int r;
        Circle(int r) {
            this.r = r;
        }
    }

    static class Rect implements Shape {
        final int w, h;
        Rect(int w, int h) {
            this.w = w;
            this.h = h;
        }
    }

    static class Square extends Rect {
        Square(int s) {
            super(s, s);
        }
    }

    static class Triangle implements Shape {
        final int b, h;
        Triangle(int b, int h) {
            this.b = b;
            this.h = h;
        }
    }

    static class Group implements Shape {
        final Shape[] parts;
        Group(Shape... parts) {
            this.parts = parts;
        }
    }

    static String describe(Object o) {
        if (o instanceof Circle c) {
            return "circle " + c.r;
        } else if (o instanceof Square s) {
            return "square " + s.w;
        } else if (o instanceof Rect r) {
            return "rect " + r.w + "x" + r.h;
        } else if (o instanceof Triangle t) {
            return "tri " + t.b + "x" + t.h;
        } else if (o instanceof Group g) {
            return "group " + g.parts.length;
        } else if (o == null) {
            return "null";
        }
        return "unknown";
    }

    static String visit(Object o) {
        if (o instanceof Group g) {
            String out = "(";
            for (int i = 0; i < g.parts.length; i++) {
                if (i > 0) {
                    out += " ";
                }
                out += visit(g.parts[i]);
            }
            return out + ")";
        } else if (o instanceof Circle c) {
            return "C" + c.r;
        } else if (o instanceof Square s) {
            return "S" + s.w;
        } else if (o instanceof Rect r) {
            return "R" + r.w + "x" + r.h;
        } else if (o instanceof Triangle t) {
            return "T" + t.b + "x" + t.h;
        }
        return "?";
    }

    public static void main(String[] args) {
        Shape c = new Circle(2);
        Shape s = new Square(3);
        Shape r = new Rect(2, 5);
        Shape t = new Triangle(4, 6);
        Shape g = new Group(c, s, r, t);
        System.out.println(describe(c) + " " + describe(s) + " " + describe(r));
        System.out.println(describe(t) + " " + describe(g));
        System.out.println(describe(null) + " " + describe("shape"));
        System.out.println(visit(c) + " " + visit(g));
        System.out.println(visit(null) + " " + visit(Integer.valueOf(1)));
    }
}
