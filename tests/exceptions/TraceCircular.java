/** JLS 11.3: a cycle of causes is printed with a circular reference. */
class TraceCircular {
    public static void main(String[] args) {
        RuntimeException a = new RuntimeException("outer");
        RuntimeException b = new RuntimeException("inner", a);
        a.initCause(b);
        System.out.println("before");
        throw a;
    }
}
