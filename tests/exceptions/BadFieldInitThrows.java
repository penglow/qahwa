/** JLS 8.4.6, 8.8.5: a field initializer may not throw an unhandled checked exception. */
class BadFieldInitThrows {
    int value = risky();
    static int risky() throws java.io.IOException {
        throw new java.io.IOException("x");
    }
    public static void main(String[] args) {
        System.out.println(new BadFieldInitThrows().value);
    }
}
