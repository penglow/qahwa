class StaticFailure {
    static int zero = 0;
    // jls: 15.17.2-210#3
    static int value = 1 / zero;

    public static void main(String[] args) {
        System.out.println(value);
    }
}
