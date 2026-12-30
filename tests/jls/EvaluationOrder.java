/** JLS 15.6, 15.7, 15.14, 15.15: expression evaluation order and abrupt operands. */
class EvaluationOrder {
    static int side(String label, int value) {
        System.out.print(label + " ");
        return value;
    }

    static int boomInt() { throw new IllegalStateException("boom"); }

    static int leftBoom() {
        System.out.print("left ");
        throw new IllegalStateException("left");
    }

    static int leftValue() {
        System.out.print("left ");
        return 5;
    }

    static int rightZero() {
        System.out.print("right ");
        return 0;
    }

    static int argBoom() {
        System.out.print("b ");
        throw new IllegalStateException("arg");
    }

    static int takeThree(int a, int b, int c) {
        System.out.print("called ");
        return a + b + c;
    }

    static int indexBoom() { throw new IllegalStateException("index"); }

    // jls: 15.6-120#1
    static void expressionThrowsCompletesAbruptly() {
        try {
            int x = 1 + boomInt();
            System.out.println(x);
        } catch (IllegalStateException e) {
            System.out.println("caught " + e.getMessage());
        }
    }

    // jls: 15.6-300
    static void evaluationStopsAfterException() {
        try {
            int x = side("a", 1) + boomInt() + side("c", 3);
            System.out.println(x);
        } catch (IllegalStateException e) {
            System.out.println("caught " + e.getMessage());
        }
    }

    // jls: 15.7.1-120
    static void leftOperandAbruptSkipsRight() {
        try {
            int x = leftBoom() + side("right", 2);
            System.out.println(x);
        } catch (IllegalStateException e) {
            System.out.println("caught " + e.getMessage());
        }
    }

    // jls: 15.7.2-110
    static void divisionThrowsAfterOperands() {
        try {
            int a = leftValue() / rightZero();
            System.out.println(a);
        } catch (ArithmeticException e) {
            System.out.println("divide " + e.getClass().getSimpleName());
        }
        try {
            int a = leftValue() % rightZero();
            System.out.println(a);
        } catch (ArithmeticException e) {
            System.out.println("remainder " + e.getClass().getSimpleName());
        }
        try {
            int a = leftBoom() / rightZero();
            System.out.println(a);
        } catch (RuntimeException e) {
            System.out.println("abrupt " + e.getClass().getSimpleName());
        }
    }

    // jls: 15.7.4-110
    static void laterArgumentsNotEvaluated() {
        try {
            int x = takeThree(side("a", 1), argBoom(), side("c", 3));
            System.out.println(x);
        } catch (IllegalStateException e) {
            System.out.println("caught " + e.getMessage());
        }
    }

    // jls: 15.14.2-200#1
    static void postfixIncrementOperandAbrupt() {
        int[] a = {5};
        try {
            a[indexBoom()]++;
        } catch (IllegalStateException e) {
            System.out.println("postfix inc " + e.getMessage() + " value=" + a[0]);
        }
    }

    // jls: 15.14.3-200#1
    static void postfixDecrementOperandAbrupt() {
        int[] a = {5};
        try {
            a[indexBoom()]--;
        } catch (IllegalStateException e) {
            System.out.println("postfix dec " + e.getMessage() + " value=" + a[0]);
        }
    }

    // jls: 15.15.1-200#1
    static void prefixIncrementOperandAbrupt() {
        int[] a = {5};
        try {
            ++a[indexBoom()];
        } catch (IllegalStateException e) {
            System.out.println("prefix inc " + e.getMessage() + " value=" + a[0]);
        }
    }

    // jls: 15.15.2-200#1
    static void prefixDecrementOperandAbrupt() {
        int[] a = {5};
        try {
            --a[indexBoom()];
        } catch (IllegalStateException e) {
            System.out.println("prefix dec " + e.getMessage() + " value=" + a[0]);
        }
    }

    public static void main(String[] args) {
        expressionThrowsCompletesAbruptly();
        evaluationStopsAfterException();
        leftOperandAbruptSkipsRight();
        divisionThrowsAfterOperands();
        laterArgumentsNotEvaluated();
        postfixIncrementOperandAbrupt();
        postfixDecrementOperandAbrupt();
        prefixIncrementOperandAbrupt();
        prefixDecrementOperandAbrupt();
    }
}
