/** JLS 15.12.4.5-110#2: no memory for an activation frame throws StackOverflowError. */
class StackOverflowRule {
    static int recurse(int n) {
        return recurse(n + 1) + 1;
    }

    // jls: 15.12.4.5-110#2
    static void activationFrameOutOfMemory() {
        try {
            recurse(0);
            System.out.println("no error");
        } catch (StackOverflowError e) {
            System.out.println("caught " + e.getClass().getSimpleName());
        }
    }

    public static void main(String[] args) {
        activationFrameOutOfMemory();
    }
}
