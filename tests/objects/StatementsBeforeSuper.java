// Statements before super(...) (Java 25, JEP 513): fields may be set, and are seen by the superclass.
class StatementsBeforeSuper {
    static class Base {
        Base(int n) { System.out.println("Base " + n); show(); }
        void show() { }
    }
    static class Derived extends Base {
        final int size;
        int other = 4;
        Derived(int n) {
            int twice = n * 2;
            if (twice < 0) twice = 0;
            size = twice;
            super(twice + 1);
            System.out.println("Derived " + size + " " + other);
        }
        void show() { System.out.println("show " + size + " " + other); }
    }

    public static void main(String[] args) {
        new Derived(3);
        new Derived(-3);
    }
}
