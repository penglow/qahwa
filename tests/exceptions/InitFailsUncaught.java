/** JLS 12.4.2: an uncaught ExceptionInInitializerError raised inside a method that uses another class. */
class InitFailsUncaught {
    static class Holder {
        static int value = 42;
        static {
            System.out.println("Holder init");
            if (true) throw new IllegalStateException("init failed");
        }
    }
    static int use() {
        return Holder.value;
    }
    public static void main(String[] args) {
        System.out.println("before");
        use();
        System.out.println("after");
    }
}
