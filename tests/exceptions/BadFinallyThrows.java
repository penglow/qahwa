/** JLS 14.20.2: a finally block may throw only checked exceptions that are caught or declared. */
class BadFinallyThrows {
    static void work() {
        try {
            System.out.println("try");
        } finally {
            throw new java.io.IOException("from finally");
        }
    }
    public static void main(String[] args) {
        System.out.println("main");
    }
}
