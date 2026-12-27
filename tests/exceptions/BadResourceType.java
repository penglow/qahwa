/** JLS 14.20.3: a try-with-resources resource must be a subtype of AutoCloseable. */
class BadResourceType {
    static class NotCloseable { }
    public static void main(String[] args) {
        try (NotCloseable r = new NotCloseable()) {
            System.out.println(r);
        }
    }
}
