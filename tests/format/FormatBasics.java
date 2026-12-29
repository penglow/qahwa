// The five ways to format text, with every conversion once.
class FormatBasics {
    public static void main(String[] args) {
        System.out.println(String.format("d=%d x=%x X=%X o=%o", 42, 255, 255, 8));
        System.out.println(String.format("f=%f e=%e E=%E g=%g G=%G a=%a", 1.5, 1234.5, 1234.5, 0.00001234, 1e10, 1.5));
        System.out.println(String.format("s=%s S=%S c=%c C=%C", "hi", "hi", 'a', 'a'));
        System.out.println(String.format("b=%b B=%B h=%h H=%H", true, false, "abc", "abc"));
        System.out.println("line%nnext %% done".formatted());
        System.out.println("%s has %d items (%.1f%%)".formatted("cart", 3, 12.5));
        System.out.printf("printf %5d|%-5s|%n", 7, "a");
        System.out.format("format %.2f%n", 3.14159);
        System.err.printf("err %s %d%n", "line", -3);
        System.out.printf("dec=%d hex=%x oct=%o%n", -1, -1, -1);
        System.out.format("char=%c code=%d%n", 'Z', (int) 'Z');
        System.err.format("err2 %b %B%n", false, false);
        System.out.println(String.format("hash=%h upper=%S", "fmt", "fmt"));
        System.out.println(String.format("float=%f double=%g", 1.5f, 2.5));
        System.out.println(String.format("percent=%d%%", 100));
        System.out.printf("no newline");
        System.out.printf("%n");
        System.out.println("after".formatted());
        System.out.println(String.format("%s", (Object) null));
        System.out.println(String.format("%d %x", (byte) 7, (short) 255));
    }
}
