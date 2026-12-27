/** JLS 8.7, 12.4.2: a static initializer must be able to complete normally. */
class BadStaticInitThrows {
    static {
        throw new RuntimeException("always");
    }
    public static void main(String[] args) {
        System.out.println("main");
    }
}
