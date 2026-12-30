// JLS 8.9.2: an enum constructor cannot contain a superclass constructor call.
enum BadSuperCall {
    X;
    BadSuperCall() {
        super();
    }
    public static void main(String[] args) {
        System.out.println(X);
    }
}
