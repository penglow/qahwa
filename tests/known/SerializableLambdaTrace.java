class SerializableLambdaTrace {
    public static void main(String[] args) {
        Runnable r = (Runnable & java.io.Serializable) () -> { throw new IllegalStateException("x"); };
        try { r.run(); } catch (RuntimeException e) {
            System.out.println(e.getStackTrace()[0].getMethodName());
        }
    }
}
