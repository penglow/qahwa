// JLS 8.9.2: every enum constant must implement an abstract method of its enum.
enum BadAbstractEnum {
    X, Y;
    abstract int cost();
    public static void main(String[] args) {
        System.out.println(X.cost());
    }
}
