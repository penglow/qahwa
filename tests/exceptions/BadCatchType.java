/** JLS 14.20.1: the type of a catch parameter must be a subclass of Throwable. */
class BadCatchType {
    public static void main(String[] args) {
        try {
            System.out.println("x");
        } catch (String s) {
            System.out.println(s);
        }
    }
}
