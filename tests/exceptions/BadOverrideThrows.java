/** JLS 8.4.6: an overriding method may not add a checked exception. */
class BadOverrideThrows {
    static class Base {
        void work() { }
    }
    static class Sub extends Base {
        void work() throws java.io.IOException { }
    }
    public static void main(String[] args) {
        new Sub();
    }
}
