// Which line stands for a class in a stack trace: that of its first word, for a method that javac adds.
class ClassLines {
    static class P { static int z; P() { if (z > 0) z = z / 0; } }
    static
    final
    class
    Q
    extends P {
    }
    interface S { Object get(); }
    @Deprecated
    static
    final
    class
    R
    implements S {
      public String get() { return "" + 1 / P.z; }
    }
    public static void main(String[] a) {
        P.z = 1;
        if (a.length > 0) {
            new Q();
        }
        P.z = 0;
        S s = new R();
        s.get();
    }
}
