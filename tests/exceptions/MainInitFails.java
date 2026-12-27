/** JLS 12.4.2: the static initializer of the main class fails before main runs. */
class MainInitFails {
    static final int VALUE = compute();
    static int compute() {
        System.out.println("computing");
        throw new IllegalStateException("main init failed");
    }
    public static void main(String[] args) {
        System.out.println("main runs " + VALUE);
    }
}
