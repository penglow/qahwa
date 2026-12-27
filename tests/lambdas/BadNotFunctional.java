class BadNotFunctional {
    interface Two {
        void a();
        void b();
    }
    public static void main(String[] args) {
        Two t = () -> {};
    }
}
