// Equal constants are one object; strings made at run time are not (JLS 3.10.5).
class Identity {
    static final String HELLO = "hel" + "lo";
    static class Other { static String hello = "hello"; }

    public static void main(String[] args) {
        String lo = "lo";
        final String fixed = "lo";
        System.out.println(HELLO == "hello");
        System.out.println(Other.hello == HELLO);
        System.out.println(("hel" + lo) == HELLO);
        System.out.println(("hel" + fixed) == HELLO);
        System.out.println(("hel" + lo).equals(HELLO));
        System.out.println(("hel" + lo).intern() == HELLO);
        System.out.println(new String("hello") == HELLO);
        System.out.println(HELLO.toString() == HELLO);
    }
}
