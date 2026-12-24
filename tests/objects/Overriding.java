// The class of the object chooses the method, the type of the variable chooses the field (JLS 8.3, 15.12.4).
class Overriding {
    static class A {
        String name = "A";
        String who() { return "A.who"; }
        String call() { return who(); }
        static String fixed() { return "A.fixed"; }
        private String secret() { return "A.secret"; }
        String open() { return secret(); }
    }

    static class B extends A {
        String name = "B";
        String who() { return "B.who, above it " + super.who(); }
        static String fixed() { return "B.fixed"; }
        private String secret() { return "B.secret"; }
        String names() { return name + super.name + ((A) this).name; }
    }

    static class C extends B {
        String who() { return "C.who, above it " + super.who(); }
    }

    public static void main(String[] args) {
        A a = new C();
        System.out.println(a.who());
        System.out.println(a.call());
        System.out.println(a.open());
        System.out.println(a.name);
        System.out.println(((B) a).name);
        System.out.println(((B) a).names());
        System.out.println(A.fixed() + B.fixed() + C.fixed());
    }
}
