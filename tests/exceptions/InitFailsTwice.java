/** JLS 12.4.2: after a caught first failure, a second use throws NoClassDefFoundError uncaught. */
class InitFailsTwice {
    static class K {
        static int v = 5;
        static {
            System.out.println("K init");
            if (true) throw new IllegalStateException("bad init");
        }
    }
    public static void main(String[] args) {
        try {
            System.out.println(K.v);
        } catch (Throwable t) {
            System.out.println("first caught " + t.getClass().getName() + " cause=" + (t.getCause() == null ? "null" : t.getCause().toString()));
        }
        System.out.println("before second");
        System.out.println(K.v);
    }
}
