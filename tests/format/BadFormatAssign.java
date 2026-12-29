// The result of String.format is a String, not an int.
class BadFormatAssign {
    static String label(int n) {
        return String.format("item %d", n);
    }

    static void show(String text) {
        System.out.println(text);
    }

    public static void main(String[] args) {
        String name = label(3);
        show(name);
        // A format result must be parsed before it becomes an int.
        int parsed = Integer.parseInt(label(4).substring(5));
        System.out.println(parsed);
        int count = String.format("%d", 3);
        System.out.println(count);
    }
}
