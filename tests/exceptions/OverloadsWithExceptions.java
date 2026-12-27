/** JLS 15.12.2.5, 8.4.6: overloads taking exception types are chosen by static type; null picks the most specific. */
class OverloadsWithExceptions {
    static class A extends Exception { A(String m) { super(m); } }
    static class B extends RuntimeException { B(String m) { super(m); } }
    static class SubA extends A { SubA() { super("subA"); } }

    static String f(Throwable t) { return "Throwable"; }
    static String f(Exception e) { return "Exception"; }
    static String f(RuntimeException e) { return "RuntimeException"; }
    static String f(IllegalArgumentException e) { return "IllegalArgumentException"; }

    static String g(Object o) { return "Object"; }
    static String g(Throwable t) { return "Throwable"; }
    static String g(Exception e) { return "Exception"; }
    static String g(java.io.IOException e) { return "IOException"; }

    static String h(Throwable t) { return "Throwable"; }
    static String h(A a) { return "A"; }
    static String h(SubA a) { return "SubA"; }

    static String h2(Throwable t) { return "Throwable"; }
    static String h2(A a) { return "A"; }
    static String h2(B b) { return "B"; }

    static String pickByValue(Throwable t) { return f(t); }
    static String pickException(Exception e) { return f(e); }
    static String pickRuntime(RuntimeException e) { return f(e); }

    static <T extends Exception> String gen(T t) {
        return "gen:" + t.getClass().getSimpleName();
    }

    public static void main(String[] args) {
        System.out.println("literal IAE " + f(new IllegalArgumentException("x")));
        System.out.println("literal RE " + f(new RuntimeException("x")));
        System.out.println("literal Exception " + f(new Exception("x")));
        System.out.println("literal Throwable " + f(new Throwable("x")));
        Throwable t = new IllegalArgumentException("x");
        Exception e = new IllegalArgumentException("x");
        RuntimeException r = new IllegalArgumentException("x");
        IllegalArgumentException iae = new IllegalArgumentException("x");
        System.out.println("static Throwable " + f(t));
        System.out.println("static Exception " + f(e));
        System.out.println("static RuntimeException " + f(r));
        System.out.println("static IAE " + f(iae));
        System.out.println("via method " + pickByValue(iae) + " " + pickException(iae) + " " + pickRuntime(iae));
        System.out.println("null f " + f(null));
        System.out.println("null g " + g(null));
        System.out.println("null h " + h(null));
        System.out.println("null cast Throwable " + g((Throwable) null));
        System.out.println("null cast Exception " + g((Exception) null));
        System.out.println("null cast IOException " + g((java.io.IOException) null));
        System.out.println("null cast Object " + g((Object) null));
        System.out.println("null IAE " + f((IllegalArgumentException) null));
        System.out.println("generic " + gen(new A("a")) + " " + gen(new B("b")) + " " + gen(new SubA()));
        System.out.println("sub " + f(new SubA()) + " " + g(new SubA()) + " " + h(new SubA()));
        A an = null;
        B bn = null;
        System.out.println("typed null " + h(an) + " " + h2(an) + " " + h2(bn) + " " + h2((Throwable) null));
        Exception hidden = new java.io.IOException("io");
        System.out.println("hidden " + g(hidden) + " " + f(hidden));
        // strict invocation: a subtype of the parameter's declared type still picks the declared overload
        java.io.FileNotFoundException fnf = new java.io.FileNotFoundException("f");
        System.out.println("fnf " + g(fnf));
        // a lambda is not an exception type, so only Object applies
        Object obj = "text";
        System.out.println("object " + g(obj));
    }
}
