// javac accepts this cast; it fails when it runs.
class WrongCast {
    static class A { }
    static class B extends A { }

    public static void main(String[] args) {
        A a = new A();
        System.out.println("before");
        B b = (B) a;
        System.out.println(b);
    }
}
