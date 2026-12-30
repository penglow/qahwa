// JLS 8.9.2: a constructor may not refer to a non-constant static field of its enum.
enum BadStaticFieldInConstructor {
    X(3), Y(4);
    static int total = 10;
    final int value;
    BadStaticFieldInConstructor(int value) {
        this.value = value + total;
    }
    public static void main(String[] args) {
        System.out.println(X.value + " " + Y.value + " " + total);
    }
}
