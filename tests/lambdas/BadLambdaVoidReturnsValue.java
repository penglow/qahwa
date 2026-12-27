class BadLambdaVoidReturnsValue {
    public static void main(String[] args) {
        Runnable r = () -> { return 1; };
    }
}
