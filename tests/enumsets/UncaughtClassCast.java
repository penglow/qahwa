class UncaughtClassCast {
    enum Color { RED, GREEN }

    public static void main(String[] args) {
        System.out.println("before " + Color.class.cast(Color.RED));
        Object wrong = Color.class.cast("text");
        System.out.println("wrong " + wrong);
    }
}
