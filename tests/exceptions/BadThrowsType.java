/** JLS 8.4.6: a throws clause may name only types that are subclasses of Throwable. */
class BadThrowsType {
    void work() throws String { }
    public static void main(String[] args) {
    }
}
