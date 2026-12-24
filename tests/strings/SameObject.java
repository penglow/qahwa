// Where the JDK gives back the same string, or the constant "".
class SameObject {
    public static void main(String[] args) {
        String s = new String("abc"), e = new String("");
        System.out.println("a".repeat(0) == "");
        System.out.println(e.repeat(3) == "");
        System.out.println(s.repeat(1) == s);
        System.out.println(new StringBuilder().toString() == "");
        System.out.println(new StringBuilder("x").substring(1) == "");
        System.out.println(new StringBuilder("x").deleteCharAt(0).toString() == "");
        System.out.println(s.replace("a", "a") == s);
        System.out.println(s.replace("q", "a") == s);
        System.out.println(s.replace('a', 'a') == s);
        System.out.println(e.strip() == "");
        System.out.println(e.strip() == e);
        System.out.println(s.strip() == s);
        System.out.println(e.trim() == e);
        System.out.println(new String("  ").strip() == "");
        System.out.println(s.substring(3) == "");
        System.out.println(s.substring(0) == s);
        System.out.println(s.concat("") == s);
    }
}
