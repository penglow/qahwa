// Object's methods and those with a body on the interface CharSequence.
class TextInterface {
    static void show(CharSequence s) {
        System.out.println(s.toString() + s.length() + s.isEmpty() + s.charAt(0) + s.subSequence(1, 2) + s.equals("abc") + (s.hashCode() == "abc".hashCode()));
    }

    public static void main(String[] args) {
        show("abc");
        CharSequence b = new StringBuilder("xyz");
        System.out.println(b.toString() + b.length() + b.isEmpty() + b.charAt(0) + b.subSequence(1, 2) + b.equals("xyz"));
        System.out.println("true".equalsIgnoreCase(b.isEmpty() ? "TRUE" : "True") + " " + "abc".concat(args.length + ""));
    }
}
