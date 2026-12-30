// JLS 8.9.2: an enum cannot declare a finalizer.
enum BadFinalize {
    X;
    protected void finalize() {
        System.out.println("bye");
    }
    public static void main(String[] args) {
        System.out.println(X);
    }
}
