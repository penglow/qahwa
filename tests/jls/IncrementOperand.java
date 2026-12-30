/** JLS 15.14.2, 15.14.3, 15.15.1, 15.15.2: abrupt operand evaluation of increment and decrement. */
class IncrementOperand {
    static int indexBoom() { throw new IllegalStateException("index"); }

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
        postfixIncrementOperandAbrupt();
        postfixDecrementOperandAbrupt();
        prefixIncrementOperandAbrupt();
        prefixDecrementOperandAbrupt();
    }
}
