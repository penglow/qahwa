/** JLS 14.18: the expression of a throw statement must have a Throwable type. */
class BadThrowType {
    public static void main(String[] args) {
        throw "not a throwable";
    }
}
