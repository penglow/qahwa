// yield, break, continue and labeled break inside switch statements and expressions.
class YieldAndBreak {
    sealed interface I permits A, B, C {}
    static final class A implements I {}
    static final class B implements I {}
    static final class C implements I {}

    static int yieldArrow(I item) {
        return switch (item) {
            case A a -> {
                int n = 10;
                yield n + 1;
            }
            case B b -> {
                yield 20;
            }
            case C c -> 30;
        };
    }

    static int yieldColon(int n) {
        return switch (n) {
            case 1:
                int x = n + 2;
                yield x * 2;
            case 2:
                yield 4;
            default:
                yield 0;
        };
    }

    static String loop(int rounds) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < rounds; i++) {
            switch (i % 3) {
                case 0 -> {
                    out.append("zero;");
                    continue;
                }
                case 1 -> {
                    out.append("one;");
                }
                default -> {
                    out.append("two;");
                }
            }
            out.append("after").append(i).append(';');
        }
        return out.toString();
    }

    static String labeled(int n) {
        StringBuilder out = new StringBuilder();
        outer: for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                switch (i + j) {
                    case 2 -> {
                        out.append("break").append(i).append(j).append(';');
                        break outer;
                    }
                    default -> out.append(i).append(j).append(';');
                }
            }
        }
        return out.toString();
    }

    static int allReturn(I item) {
        switch (item) {
            case A a -> {
                return 1;
            }
            case B b -> {
                return 2;
            }
            case C c -> {
                return 3;
            }
        }
    }

    public static void main(String[] args) {
        I[] items = { new A(), new B(), new C() };
        for (I item : items) {
            System.out.println(yieldArrow(item) + " " + allReturn(item));
        }
        for (int n = 1; n <= 3; n++) {
            System.out.println("yield " + n + "=" + yieldColon(n));
        }
        System.out.println("loop=" + loop(7));
        System.out.println("labeled=" + labeled(1));
    }
}
