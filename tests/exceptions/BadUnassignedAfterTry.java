/** JLS 16.2.15: a local assigned only in try is not definitely assigned after try-catch. */
class BadUnassignedAfterTry {
    public static void main(String[] args) {
        int x;
        try {
            x = 1;
        } catch (RuntimeException e) {
            System.out.println("caught");
        }
        System.out.println(x);
    }
}
