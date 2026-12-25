class WrongBound {
    static <T extends Number> T cast(Object o) { @SuppressWarnings("unchecked") T t = (T) o; return t; }
    public static void main(String[] args) {
        Object o = cast(5);
        System.out.println(o);
        cast("five");
    }
}
