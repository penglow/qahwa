// A pattern switch over null without a null label ends with an uncaught NullPointerException.
class NullUncaught {
    sealed interface Item permits Book, Pen {}
    record Book(String title) implements Item {}
    record Pen(int ink) implements Item {}

    static String label(Item item) {
        return switch (item) {
            case Book b -> "book:" + b.title();
            case Pen p -> "pen:" + p.ink();
        };
    }

    static String describe(Object value) {
        return switch (value) {
            case String s -> "string:" + s;
            case Integer i -> "int:" + i;
            default -> "other";
        };
    }

    static Item first() {
        return new Book("Java");
    }

    public static void main(String[] args) {
        Item item = first();
        System.out.println(label(item));
        System.out.println(describe("text"));
        System.out.println(describe(7));
        Item missing = null;
        System.out.println("before failing switch");
        System.out.println(label(missing));
        System.out.println("not reached");
    }
}
