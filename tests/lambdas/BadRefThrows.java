class BadRefThrows {
    static void io() throws java.io.IOException { throw new java.io.IOException(); }
    public static void main(String[] args) {
        Runnable r = BadRefThrows::io;
    }
}
