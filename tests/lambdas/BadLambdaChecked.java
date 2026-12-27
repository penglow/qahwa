class BadLambdaChecked {
    public static void main(String[] args) {
        Runnable r = () -> { throw new java.io.IOException("x"); };
    }
}
