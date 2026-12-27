class BadLambdaUninitialized {
    public static void main(String[] args) {
        int x;
        Runnable r = () -> System.out.println(x);
        x = 1;
        r.run();
    }
}
