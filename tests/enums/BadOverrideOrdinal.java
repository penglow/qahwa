// JLS 8.9.3: ordinal() is inherited as a final method from Enum.
enum BadOverrideOrdinal {
    X;
    int ordinal() {
        return 7;
    }
    public static void main(String[] args) {
        System.out.println(X.ordinal());
    }
}
