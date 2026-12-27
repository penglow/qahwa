class BadFunctionalAnnotation {
    @FunctionalInterface
    interface NotOne {
        void a();
        void b();
    }
    public static void main(String[] args) {}
}
