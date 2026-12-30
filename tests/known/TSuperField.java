class Base { static String x = null; }
class Mid extends Base {
    class Inner {
        void f() {
            System.out.println(Mid.super.x.length());
        }
    }
}
class TSuperField {
    public static void main(String[] args) {
        try { new Mid().new Inner().f(); }
        catch (RuntimeException e) { System.out.println(e.getMessage()); }
    }
}
