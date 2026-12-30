/** JLS 15.28, 14.21: switch expressions, result expressions and yield. */
class SwitchExpressions {
    static boolean guardThrows() { throw new IllegalArgumentException("guard"); }
    static int selectInt() { throw new IllegalStateException("selector"); }
    static int yieldBoom() { throw new IllegalStateException("yield expr"); }

    // jls: 15.28.2-100#2
    static void selectorAbrupt() {
        try {
            int x = switch (selectInt()) {
                case 1 -> 1;
                default -> 2;
            };
            System.out.println(x);
        } catch (IllegalStateException e) {
            System.out.println("caught " + e.getMessage());
        }
    }

    // jls: 15.28.2-200-A
    static void labelAbrupt() {
        Object o = "text";
        try {
            int x = switch (o) {
                case String s when guardThrows() -> 1;
                default -> 2;
            };
            System.out.println(x);
        } catch (IllegalArgumentException e) {
            System.out.println("label " + e.getMessage());
        }
    }

    // jls: 15.28.2-200-B-A
    static void nullSelector() {
        String s = null;
        try {
            int x = switch (s) {
                case "a" -> 1;
                default -> 2;
            };
            System.out.println(x);
        } catch (NullPointerException e) {
            System.out.println("null " + e.getClass().getSimpleName());
        }
    }

    // jls: 15.28.2-300-A
    static void resultExpressionAbrupt() {
        try {
            int x = switch (1) {
                case 1 -> yieldBoom();
                default -> 0;
            };
            System.out.println(x);
        } catch (IllegalStateException e) {
            System.out.println("rule " + e.getMessage());
        }
    }

    // jls: 15.28.2-300-B
    static void yieldValueCompletesNormally() {
        int x = switch (2) {
            case 1 -> 10;
            case 2 -> { yield 20; }
            default -> { yield 30; }
        };
        System.out.println("yield " + x);
    }

    // jls: 15.28.2-300-C
    static void statementAbrupt() {
        try {
            int x = switch (1) {
                case 1 -> { throw new IllegalStateException("stmt"); }
                default -> 0;
            };
            System.out.println(x);
        } catch (IllegalStateException e) {
            System.out.println("caught " + e.getMessage());
        }
    }

    // jls: 14.21-400#2
    static void yieldExpressionAbrupt() {
        try {
            int x = switch (1) {
                case 1 -> { yield yieldBoom(); }
                default -> 0;
            };
            System.out.println(x);
        } catch (IllegalStateException e) {
            System.out.println("caught " + e.getMessage());
        }
    }

    // jls: 14.21-400#3
    static void yieldExpressionValue() {
        int x = switch (1) {
            case 1 -> { System.out.println("before yield"); yield 42; }
            default -> 0;
        };
        System.out.println("after yield " + x);
    }

    public static void main(String[] args) {
        selectorAbrupt();
        labelAbrupt();
        nullSelector();
        resultExpressionAbrupt();
        yieldValueCompletesNormally();
        statementAbrupt();
        yieldExpressionAbrupt();
        yieldExpressionValue();
    }
}
