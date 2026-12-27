/** JLS 14.20.1: alternatives of a multi-catch may not be related by subclassing. */
class BadMultiCatchSubclass {
    public static void main(String[] args) {
        try {
            throw new java.io.FileNotFoundException("x");
        } catch (java.io.IOException | java.io.FileNotFoundException e) {
            System.out.println("no");
        }
    }
}
