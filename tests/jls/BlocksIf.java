/** JLS 14.1, 14.2, 14.7, 14.9: blocks, labels and if statements with abrupt completion. */
class BlocksIf {
    static boolean conditionThrows() { throw new IllegalStateException("condition"); }

    // jls: 14.1-120
    static void abruptStatementStopsBlock() {
        StringBuilder order = new StringBuilder();
        try {
            order.append("one ");
            if (order.length() > 0) throw new IllegalStateException("stop");
            order.append("two ");
        } catch (RuntimeException e) {
            order.append("caught");
        }
        System.out.println(order);
    }

    // jls: 14.1-140#1
    static void expressionCompletesAbruptly() {
        try {
            int x = 1 + 1 / zero();
            System.out.println(x);
        } catch (ArithmeticException e) {
            System.out.println("expression abrupt " + e.getClass().getSimpleName());
        }
    }

    static int zero() { return 0; }

    // jls: 14.1-140#2
    static void onlyExceptionsEndExpressions() {
        try {
            int flag = 1;
            int x = switch (flag) {
                case 1 -> { throw new IllegalStateException("thrown"); }
                default -> 0;
            };
            System.out.println(x);
        } catch (IllegalStateException e) {
            System.out.println("throw expression " + e.getMessage());
        }
        try {
            int x = 1 / zero();
            System.out.println(x);
        } catch (ArithmeticException e) {
            System.out.println("runtime expression " + e.getClass().getSimpleName());
        }
    }

    // jls: 14.2-200#3
    static void blockAbruptPropagates() {
        RuntimeException ex = new RuntimeException("block");
        try {
            {
                if (ex != null) throw ex;
            }
        } catch (RuntimeException e) {
            System.out.println("same=" + (e == ex));
        }
    }

    // jls: 14.7-310#1
    static void labeledBreakCompletesNormally() {
        label: {
            if (true) break label;
            System.out.println("not printed");
        }
        System.out.println("after labeled block");
    }

    // jls: 14.7-310#2
    static void labeledOtherAbruptPropagates() {
        try {
            label: {
                throw new IllegalArgumentException("through label");
            }
        } catch (IllegalArgumentException e) {
            System.out.println("caught " + e.getMessage());
        }
    }

    // jls: 14.9.1-110
    static void ifThenAbrupt() {
        try {
            if (conditionThrows()) System.out.println("then");
        } catch (IllegalStateException e) {
            System.out.println("expression " + e.getMessage());
        }
        Boolean box = null;
        try {
            if (box) System.out.println("then");
        } catch (NullPointerException e) {
            System.out.println("unboxing " + e.getClass().getSimpleName());
        }
        boolean value = false;
        if (value) System.out.println("bad");
        System.out.println("valid if");
    }

    // jls: 14.9.2-110
    static void ifElseAbrupt() {
        try {
            if (conditionThrows()) System.out.println("then"); else System.out.println("else");
        } catch (IllegalStateException e) {
            System.out.println("expression " + e.getMessage());
        }
        Boolean box = null;
        try {
            if (box) System.out.println("then"); else System.out.println("else");
        } catch (NullPointerException e) {
            System.out.println("unboxing " + e.getClass().getSimpleName());
        }
        boolean value = true;
        System.out.println(value ? "then" : "else");
    }

    public static void main(String[] args) {
        abruptStatementStopsBlock();
        expressionCompletesAbruptly();
        onlyExceptionsEndExpressions();
        blockAbruptPropagates();
        labeledBreakCompletesNormally();
        labeledOtherAbruptPropagates();
        ifThenAbrupt();
        ifElseAbrupt();
    }
}
