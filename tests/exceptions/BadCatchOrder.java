/** JLS 14.20.1: a catch of a superclass before its subclass is unreachable. */
class BadCatchOrder {
    public static void main(String[] args) {
        try {
            throw new IllegalArgumentException("x");
        } catch (RuntimeException e) {
            System.out.println("first");
        } catch (IllegalArgumentException e) {
            System.out.println("second");
        }
    }
}
