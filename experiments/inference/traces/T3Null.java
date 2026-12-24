/** Which conditionals unbox? Prints what each does when the boxed arm is null. */
class T3Null {
    static <T> T id(T t) { return t; }
    static Integer boxed() { return null; }
    static String run(java.util.function.Supplier<Object> s) {
        try { return String.valueOf(s.get()); } catch (NullPointerException e) { return "NullPointerException"; }
    }
    public static void main(String[] a) {
        boolean b = a.length == 0;
        Integer none = null;
        java.util.List<Integer> list = java.util.Arrays.asList((Integer) null);
        System.out.println("Integer x = b ? id(none) : 0      " + run(() -> { Integer x = b ? id(none) : 0; return x; }));
        System.out.println("var x = b ? id(none) : 0          " + run(() -> { var x = b ? id(none) : 0; return x; }));
        System.out.println("(b ? id(none) : 0) + \"\"           " + run(() -> (b ? id(none) : 0) + ""));
        System.out.println("Object x = b ? id(none) : 0       " + run(() -> { Object x = b ? id(none) : 0; return x; }));
        System.out.println("Integer x = b ? boxed() : 0       " + run(() -> { Integer x = b ? boxed() : 0; return x; }));
        System.out.println("Integer x = b ? list.get(0) : 0   " + run(() -> { Integer x = b ? list.get(0) : 0; return x; }));
        System.out.println("Integer x = b ? null : 0          " + run(() -> { Integer x = b ? null : 0; return x; }));
    }
}
