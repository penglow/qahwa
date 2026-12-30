/** JLS 14.11: switch statements and label selection. */
class SwitchStatements {
    record BoomRecord(int x) {
        @Override public int x() { throw new IllegalStateException("accessor"); }
    }

    static boolean guardThrows() { throw new IllegalArgumentException("guard"); }
    static Boolean nullGuard() { return null; }
    static int selectInt() { throw new IllegalStateException("selector"); }

    // jls: 14.11.1.2-100-B-C.1-A
    static void patternMatchAbrupt() {
        Object o = new BoomRecord(1);
        try {
            switch (o) {
                case BoomRecord(int x) -> System.out.println("matched " + x);
                default -> System.out.println("other");
            }
        } catch (Throwable t) {
            System.out.println("pattern " + t.getClass().getSimpleName() + " cause=" + t.getCause().getClass().getSimpleName());
        }
    }

    // jls: 14.11.1.2-100-B-C.1-C.1
    static void guardAbrupt() {
        Object o = "text";
        try {
            switch (o) {
                case String s when guardThrows() -> System.out.println("matched");
                default -> System.out.println("other");
            }
        } catch (IllegalArgumentException e) {
            System.out.println("expression " + e.getMessage());
        }
        try {
            switch (o) {
                case String s when nullGuard() -> System.out.println("matched");
                default -> System.out.println("other");
            }
        } catch (NullPointerException e) {
            System.out.println("unboxing " + e.getClass().getSimpleName());
        }
    }

    // jls: 14.11.3-100#2
    static void statementSelectorAbrupt() {
        try {
            switch (selectInt()) {
                case 1 -> System.out.println("one");
                default -> System.out.println("default");
            }
        } catch (IllegalStateException e) {
            System.out.println("caught " + e.getMessage());
        }
    }

    // jls: 14.11.3-200-A
    static void statementLabelAbrupt() {
        Object o = "text";
        try {
            switch (o) {
                case String s when guardThrows() -> System.out.println("matched");
                default -> System.out.println("other");
            }
        } catch (IllegalArgumentException e) {
            System.out.println("label " + e.getMessage());
        }
    }

    // jls: 14.11.3-200-B-A
    static void statementNullSelector() {
        String s = null;
        try {
            switch (s) {
                case "a" -> System.out.println("a");
                default -> System.out.println("default");
            }
        } catch (NullPointerException e) {
            System.out.println("null " + e.getClass().getSimpleName());
        }
    }

    // jls: 14.11.3-300-A
    static void switchBreakCompletesNormally() {
        int x = 0;
        switch (1) {
            case 1:
                x = 1;
                break;
            case 2:
                x = 2;
                break;
            default:
                x = 3;
        }
        System.out.println("x=" + x);
    }

    // jls: 14.11.3-300-B
    static void switchBlockAbrupt() {
        try {
            switch (1) {
                case 1 -> throw new IllegalStateException("block");
                default -> System.out.println("default");
            }
            System.out.println("not reached");
        } catch (IllegalStateException e) {
            System.out.println("caught " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        patternMatchAbrupt();
        guardAbrupt();
        statementSelectorAbrupt();
        statementLabelAbrupt();
        statementNullSelector();
        switchBreakCompletesNormally();
        switchBlockAbrupt();
    }
}
