// A box that is null fails inside the constructor that takes its value out.
class NullIntoField {
    static class Out { int v; Out(Integer x) { v = x; } }
    static Out make(Integer x) { return new Out(x); }
    public static void main(String[] args) {
        System.out.println(make(1).v);
        make(null);
    }
}
