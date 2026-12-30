// JLS 8.9.1: the names of enum constants are distinct fields.
enum BadDuplicateConstant {
    X, Y, X;
    public static void main(String[] args) {
        System.out.println(values().length);
    }
}
