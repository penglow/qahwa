// String.format needs a format string first, not an int.
class BadFormatCall {
    static String line(int n) {
        return String.format("value %d", n);
    }

    static void show(String text) {
        System.out.println(text);
    }

    public static void main(String[] args) {
        show(line(7));
        show("ready");
        String other = String.format("%s=%d", "size", 2);
        show(other);
        // The first argument of String.format is always the format.
        String text = String.format(42, "x");
        System.out.println(text);
    }
}
