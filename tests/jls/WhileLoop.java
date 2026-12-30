/** JLS 14.12, 14.12.1: while statement and its abrupt completion. */
class WhileLoop {
    static boolean conditionThrows() { throw new IllegalStateException("condition"); }

    // jls: 14.12-310
    static void whileConditionAbrupt() {
        try {
            while (conditionThrows()) System.out.println("body");
        } catch (IllegalStateException e) {
            System.out.println("expression " + e.getMessage());
        }
        Boolean box = null;
        try {
            while (box) System.out.println("body");
        } catch (NullPointerException e) {
            System.out.println("unboxing " + e.getClass().getSimpleName());
        }
    }

    // jls: 14.12.1-100-A
    static void whileBreakCompletesNormally() {
        int i = 0;
        while (true) {
            i++;
            break;
        }
        System.out.println("after break " + i);
    }

    // jls: 14.12.1-100-B
    static void whileContinueRepeats() {
        int i = 0;
        int loops = 0;
        while (i < 4) {
            i++;
            if (i % 2 == 0) continue;
            loops++;
        }
        System.out.println("i=" + i + " loops=" + loops);
    }

    // jls: 14.12.1-100-C-B
    static void whileContinueOuterLabel() {
        int inner = 0;
        outer:
        for (int i = 0; i < 3; i++) {
            int j = 0;
            while (j < 5) {
                j++;
                if (j == 2) continue outer;
                inner++;
            }
        }
        System.out.println("inner=" + inner);
    }

    // jls: 14.12.1-100-D
    static void whileBodyAbrupt() {
        try {
            while (true) {
                throw new IllegalArgumentException("while");
            }
        } catch (IllegalArgumentException e) {
            System.out.println("caught " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        whileConditionAbrupt();
        whileBreakCompletesNormally();
        whileContinueRepeats();
        whileContinueOuterLabel();
        whileBodyAbrupt();
    }
}
