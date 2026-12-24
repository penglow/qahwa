// An error in a static initializer is not wrapped in another ExceptionInInitializerError.
class StartError {
    static int count = 3;

    static class Outer {
        static int depth = Inner.depth;
    }

    static class Inner {
        static int depth = 1 / (count - 3);
    }

    public static void main(String[] args) {
        System.out.println(count);
        System.out.println(Outer.depth);
    }
}
