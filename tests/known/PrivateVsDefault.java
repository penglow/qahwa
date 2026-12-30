class PrivateVsDefault {
    interface I { default String m() { return "default"; } }
    static class Base { private String m() { return "private"; } }
    static class Sub extends Base implements I { }
    public static void main(String[] args) {
        System.out.println(new Sub().m());
    }
}
