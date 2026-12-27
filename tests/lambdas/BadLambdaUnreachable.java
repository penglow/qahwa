class BadLambdaUnreachable {
    public static void main(String[] args) {
        Runnable r = () -> {
            return;
            System.out.println("dead");
        };
    }
}
