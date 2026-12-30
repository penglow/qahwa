// JLS 14.11.1.1: cases X and Y do not exhaust an intersection type A & B.
class BadNotExhaustiveMixed {
    interface A { String a(); }
    interface B { String b(); }
    static class X implements A, B { public String a() { return "xa"; } public String b() { return "xb"; } }
    static class Y implements A, B { public String a() { return "ya"; } public String b() { return "yb"; } }
    static String f(boolean c) {
        return switch (c ? new X() : new Y()) {
            case X x -> "X";
            case Y y -> "Y";
        };
    }
    public static void main(String[] args) {
        System.out.println(f(true));
    }
}
