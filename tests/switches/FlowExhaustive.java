// Definite assignment and reachability after an exhaustive switch without default.
class FlowExhaustive {
    sealed interface I permits A, B {}
    static final class A implements I {}
    static final class B implements I {}

    static int arrow(I item) {
        int x;
        switch (item) {
            case A a -> x = 1;
            case B b -> x = 2;
        }
        return x;
    }

    static int colon(I item) {
        int x;
        switch (item) {
            case A a:
                x = 3;
                break;
            case B b:
                x = 4;
        }
        return x;
    }

    static int fromExpression(I item) {
        int x;
        int y = switch (item) {
            case A a -> {
                x = 5;
                yield 10;
            }
            case B b -> {
                x = 6;
                yield 20;
            }
        };
        return x + y;
    }

    static boolean booleanFlag(I item) {
        boolean flag;
        boolean result = switch (item) {
            case A a -> (flag = true);
            case B b -> (flag = false);
        };
        return flag && result;
    }

    static int allReturn(I item) {
        switch (item) {
            case A a -> {
                return 7;
            }
            case B b -> {
                return 8;
            }
        }
    }

    static int allThrow(I item) {
        switch (item) {
            case A a -> {
                throw new IllegalStateException("A");
            }
            case B b -> {
                throw new IllegalStateException("B");
            }
        }
    }

    public static void main(String[] args) {
        I a = new A();
        I b = new B();
        System.out.println("arrow=" + arrow(a) + "," + arrow(b));
        System.out.println("colon=" + colon(a) + "," + colon(b));
        System.out.println("expr=" + fromExpression(a) + "," + fromExpression(b));
        System.out.println("flag=" + booleanFlag(a) + "," + booleanFlag(b));
        System.out.println("return=" + allReturn(a) + "," + allReturn(b));
        try {
            allThrow(a);
        } catch (IllegalStateException e) {
            System.out.println("thrown=" + e.getMessage());
        }
    }
}
