// A final field with a constant first value: reading it gives the constant even before it is stored,
// and reading it through null fails without a message, inside `requireNonNull`.
class ConstantFields {
    static abstract class Shape {
        Shape() {
            System.out.println("in Shape: " + about());
        }

        abstract String about();
    }

    static class Square extends Shape {
        final int sides = 4;
        final String name = "square";
        final long big = sides * 3L;
        final int made = Integer.parseInt("7");
        int plain = 5;

        String about() {
            Square me = this;
            return name + this.name + me.name + this.sides + me.sides + me.big + me.made + this.plain;
        }
    }

    static int calls;

    static Square next(boolean some) {
        calls++;
        return some ? new Square() : null;
    }

    static int use(int which, Square q) {
        return switch (which) {
            case 0 -> q.sides;
            case 1 -> ((Square) q).name.length();
            default -> next(false).sides + 1;
        };
    }

    public static void main(String[] args) {
        System.out.println(new Square().about());
        System.out.println(next(true).sides + " " + calls);
        int[] a = {2};
        a[0] *= next(true).sides;
        System.out.println(a[0] + " " + calls);
        System.out.println(use(calls, null));
    }
}
