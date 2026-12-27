/** JLS 11.2.3: a catch clause for a checked exception the try block cannot throw. */
class BadNeverThrown {
    public static void main(String[] args) {
        try {
            System.out.println("ok");
        } catch (java.io.IOException e) {
            System.out.println("never");
        }
    }
}
