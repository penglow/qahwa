/** JLS 16.2.15: a blank final variable assigned in try may have been assigned when catch runs. */
class BadFinalInTry {
    public static void main(String[] args) {
        final int x;
        try {
            x = 1;
        } catch (RuntimeException e) {
            x = 2;
        }
        System.out.println(x);
    }
}
