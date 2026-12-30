/** JLS 14.14: for statement initialization, condition, update and body completion. */
class ForLoops {
    static int side(String label, int value) {
        System.out.print(label + " ");
        return value;
    }

    static int boomInt() { throw new IllegalStateException("boom"); }

    static boolean conditionThrows() { throw new IllegalStateException("condition"); }

    // jls: 14.14.1.1-100-A.1
    static void forInitExpressionsAbrupt() {
        int i = 0;
        int j = 0;
        int k = 0;
        try {
            for (i = side("a", 1), j = boomInt(), k = side("c", 1); i < 2; i++) {
                System.out.println("body");
            }
        } catch (IllegalStateException e) {
            System.out.println("caught " + e.getMessage() + " i=" + i + " k=" + k);
        }
    }

    // jls: 14.14.1.1-100-B.1
    static void forInitDeclarationAbrupt() {
        int bodies = 0;
        try {
            for (int i = boomInt(); i < 2; i++) {
                bodies++;
            }
        } catch (IllegalStateException e) {
            System.out.println("caught " + e.getMessage() + " bodies=" + bodies);
        }
    }

    // jls: 14.14.1.2-100-A.1
    static void forConditionAbrupt() {
        try {
            for (int i = 0; conditionThrows(); i++) System.out.println("body");
        } catch (IllegalStateException e) {
            System.out.println("expression " + e.getMessage());
        }
        Boolean box = null;
        try {
            for (; box; ) System.out.println("body");
        } catch (NullPointerException e) {
            System.out.println("unboxing " + e.getClass().getSimpleName());
        }
        int count = 0;
        for (int i = 0; i < 2; i++) count++;
        System.out.println("valid count=" + count);
    }

    // jls: 14.14.1.2-100-B-A-A#2
    static void forUpdateExpressionsAbrupt() {
        int i = 0;
        int j = 0;
        int k = 0;
        try {
            for (i = 0; i < 2; i++, j = boomInt(), k = side("k", 1)) {
                System.out.print("body ");
            }
        } catch (IllegalStateException e) {
            System.out.println("caught " + e.getMessage() + " i=" + i + " k=" + k);
        }
    }

    // jls: 14.14.1.3-100-A
    static void forBreakCompletesNormally() {
        int n = 0;
        for (int i = 0; i < 5; i++) {
            n++;
            if (i == 1) break;
        }
        System.out.println("n=" + n);
    }

    // jls: 14.14.1.3-100-B
    static void forContinueDoesUpdate() {
        int updates = 0;
        for (int i = 0; i < 4; i++, updates++) {
            if (i == 1 || i == 2) continue;
        }
        System.out.println("updates=" + updates);
    }

    // jls: 14.14.1.3-100-C-B
    static void forContinueOuterLabel() {
        int inner = 0;
        outer:
        for (int oi = 0; oi < 3; oi++) {
            for (int i = 0; i < 5; i++) {
                if (i == 1) continue outer;
                inner++;
            }
        }
        System.out.println("inner=" + inner);
    }

    // jls: 14.14.1.3-100-D
    static void forBodyAbrupt() {
        int count = 0;
        try {
            for (int i = 0; i < 3; i++) {
                count++;
                if (i == 1) throw new IllegalStateException("for");
            }
        } catch (IllegalStateException e) {
            System.out.println("caught " + e.getMessage() + " count=" + count);
        }
    }

    public static void main(String[] args) {
        forInitExpressionsAbrupt();
        forInitDeclarationAbrupt();
        forConditionAbrupt();
        forUpdateExpressionsAbrupt();
        forBreakCompletesNormally();
        forContinueDoesUpdate();
        forContinueOuterLabel();
        forBodyAbrupt();
    }
}
