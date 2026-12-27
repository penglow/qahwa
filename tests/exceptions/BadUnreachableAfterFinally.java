/** JLS 14.22: statements after a try whose finally cannot complete normally are unreachable. */
class BadUnreachableAfterFinally {
    public static void main(String[] args) {
        try {
            System.out.println("try");
        } finally {
            return;
        }
        System.out.println("unreachable");
    }
}
