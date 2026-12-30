// JLS 8.9.2: an enum constructor cannot be public.
enum BadConstructorPublic {
    X(1), Y(2);
    final int n;
    public BadConstructorPublic(int n) {
        this.n = n;
    }
    public static void main(String[] args) {
        System.out.println(X.n + " " + Y.n);
    }
}
