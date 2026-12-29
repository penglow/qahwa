// String.join only joins CharSequence values, not int.
class BadJoinType {
    static String words() {
        return String.join(",", "a", "b");
    }

    static void show(String text) {
        System.out.println(text);
    }

    public static void main(String[] args) {
        show(words());
        show("joining");
        show(String.join("-", "x", "y", "z"));
        show(String.join("", "p", "q"));
        // Numbers must be changed to text before they can be joined.
        String text = String.join(",", 1, 2);
        System.out.println(text);
    }
}
