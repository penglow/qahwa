class BadNotEffectivelyFinal {
    public static void main(String[] args) {
        int x = 1;
        Runnable r = () -> System.out.println(x);
        x = 2;
        r.run();
    }
}
