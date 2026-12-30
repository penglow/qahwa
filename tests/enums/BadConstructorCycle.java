// JLS 8.8.7.2: constructors cannot call each other in a cycle.
enum BadConstructorCycle {
    X;
    BadConstructorCycle() {
        this(1);
    }
    BadConstructorCycle(int n) {
        this();
    }
    public static void main(String[] args) {
        System.out.println(X);
    }
}
