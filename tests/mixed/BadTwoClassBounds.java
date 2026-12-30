// JLS 4.4, 9.1.1: an intersection bound has at most one class.
class BadTwoClassBounds {
    interface A { }
    static class C { }
    static class D { }
    static <T extends C & D> void f(T t) { }
    public static void main(String[] args) {
        f(null);
    }
}
