public class ClassIsAnonymousEdge {
    static class A$1 {}
    static class A$ {}
    static class $ {}
    static class $1 {}
    static class Normal {}

    enum E {
        BODY { int v() { return 1; } },
        PLAIN;
        int v() { return 0; }
    }

    public static void main(String[] args) {
        class L1 {}
        Object anon = new Object() {};
        Object anonSub = new Normal() {};

        Class<?>[] cs = {
            A$1.class,
            A$.class,
            $.class,
            $1.class,
            Normal.class,
            L1.class,
            anon.getClass(),
            anonSub.getClass(),
            E.class,
            E.PLAIN.getClass(),
            E.BODY.getClass(),
            int.class,
            String[].class,
        };
        for (Class<?> c : cs) {
            System.out.println(c.getName() + " -> anon=" + c.isAnonymousClass() + " simple=" + c.getSimpleName());
        }
    }
}
