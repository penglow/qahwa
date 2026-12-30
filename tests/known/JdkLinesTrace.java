class JdkLinesTrace {
    public static void main(String[] args) {
        try {
            "a".repeat(-1);
        } catch (RuntimeException e) {
            e.printStackTrace(System.out);
        }
    }
}
