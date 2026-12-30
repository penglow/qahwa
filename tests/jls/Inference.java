/** JLS 18.4-320: inference of a throws type variable chooses RuntimeException when allowed. */
class Inference {
    static class Checked extends Exception {
        Checked(String message) { super(message); }
    }

    static <E extends Exception> void generic() throws E {}

    static <E extends Checked> void checked() throws E {}

    // jls: 18.4-320-A-B
    static void throwsVariableResolved() {
        generic();
        System.out.println("generic call ok");
        try {
            checked();
            System.out.println("checked call ok");
        } catch (Checked e) {
            System.out.println("checked caught");
        }
    }

    public static void main(String[] args) {
        throwsVariableResolved();
    }
}
