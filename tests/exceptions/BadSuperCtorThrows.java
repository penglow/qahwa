/** JLS 8.8.5: a subclass constructor must handle checked exceptions from the superclass constructor. */
class BadSuperCtorThrows {
    static class Base {
        Base() throws java.io.IOException { }
    }
    static class Sub extends Base {
        Sub() { }
    }
    public static void main(String[] args) {
        System.out.println("main");
    }
}
