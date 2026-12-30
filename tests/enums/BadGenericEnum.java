// JLS 8.9: an enum declaration cannot have type parameters.
enum BadGenericEnum<T> {
    X;
    T value;
    public static void main(String[] args) {
        System.out.println(X + " " + X.value);
    }
}
