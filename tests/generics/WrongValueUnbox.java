class WrongValueUnbox {
    static <T> T cast(Object o) { @SuppressWarnings("unchecked") T t = (T) o; return t; }
    public static void main(String[] args) {
        Integer i = cast(5);
        System.out.println(i);
        int k = WrongValueUnbox.<Integer>cast("five");
    }
}
