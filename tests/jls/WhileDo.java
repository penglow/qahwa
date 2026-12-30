/** JLS 14.12, 14.13: while and do statements and their abrupt completion. */
class WhileDo {
    static boolean conditionThrows() { throw new IllegalStateException("condition"); }

    static boolean mark(int[] calls) {
        calls[0]++;
        return true;
    }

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

    // jls: 14.13-300-A.1
    static void doConditionAbrupt() {
        int count = 0;
        try {
            do {
                count++;
            } while (conditionThrows());
        } catch (IllegalStateException e) {
            System.out.println("expression " + count + " " + e.getMessage());
        }
        Boolean box = null;
        try {
            do {
                count++;
            } while (box);
        } catch (NullPointerException e) {
            System.out.println("unboxing " + count + " " + e.getClass().getSimpleName());
        }
    }

    // jls: 14.13.1-100-A
    static void doBreakCompletesNormally() {
        int[] calls = {0};
        do {
            break;
        } while (mark(calls));
        System.out.println("condition calls=" + calls[0]);
    }

    // jls: 14.13.1-100-B#1
    static void doContinueEvaluatesCondition() {
        int i = 0;
        do {
            i++;
            continue;
        } while (i < 3);
        System.out.println("i=" + i);
    }

    // jls: 14.13.1-100-C-B
    static void doContinueOuterLabel() {
        int inner = 0;
        outer:
        for (int i = 0; i < 3; i++) {
            int j = 0;
            do {
                j++;
                if (j == 2) continue outer;
                inner++;
            } while (j < 5);
        }
        System.out.println("inner=" + inner);
    }

    // jls: 14.13.1-100-D
    static void doBodyAbrupt() {
        try {
            do {
                throw new IllegalArgumentException("do");
            } while (false);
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
        doConditionAbrupt();
        doBreakCompletesNormally();
        doContinueEvaluatesCondition();
        doContinueOuterLabel();
        doBodyAbrupt();
    }
}
