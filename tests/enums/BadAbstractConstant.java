// JLS 8.9.2: every enum constant needs a class body that implements an abstract method.
enum BadAbstractConstant {
    X {
        int cost() {
            return 1;
        }
    },
    Y;
    abstract int cost();
    public static void main(String[] args) {
        System.out.println(X.cost() + Y.cost());
    }
}
