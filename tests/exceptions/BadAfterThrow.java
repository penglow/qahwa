/** JLS 14.22: a statement after throw is unreachable. */
class BadAfterThrow {
    public static void main(String[] args) {
        throw new IllegalStateException("stop");
        System.out.println("after");
    }
}
