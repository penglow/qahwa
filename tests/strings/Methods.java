// The methods that students use most, with their edge cases.
class Methods {
    public static void main(String[] args) {
        String s = "Hello, World";
        System.out.println(s.length() + " " + "".length() + " " + "".isEmpty() + " " + " \t".isBlank());
        System.out.println(s.charAt(0) + s.charAt(4));
        System.out.println(s.indexOf('o') + " " + s.indexOf('o', 5) + " " + s.lastIndexOf('o') + " " + s.indexOf('z') + " " + s.indexOf("World") + " " + s.indexOf("") + " " + s.lastIndexOf("l"));
        System.out.println(s.substring(7) + "|" + s.substring(0, 5) + "|" + s.substring(12) + "|" + s.substring(3, 3));
        System.out.println(s.toUpperCase() + s.toLowerCase() + "  a b ".trim() + "|" + "  a b ".strip() + "|");
        System.out.println(s.replace('l', 'L') + " " + s.replace("l", "") + " " + "aaa".replace("aa", "b") + " " + "ab".replace("", "-"));
        System.out.println(s.contains("lo, ") + " " + s.startsWith("Hell") + " " + s.endsWith("d") + " " + s.startsWith("World", 7) + " " + s.endsWith(""));
        System.out.println("apple".compareTo("banana") + " " + "a".compareTo("abc") + " " + "b".compareTo("B") + " " + "b".compareToIgnoreCase("B") + " " + "x".equalsIgnoreCase("X"));
        System.out.println(s.hashCode() + " " + "".hashCode() + " " + "\uffff\uffff\uffff".hashCode());
        System.out.println("ab".repeat(3) + "|" + "ab".repeat(0) + "|" + "a".concat("b"));
        char[] c = s.toCharArray();
        System.out.println(c.length + " " + c[7] + String.valueOf(c, 0, 4) + new String(c) + String.valueOf(3) + String.valueOf(true) + String.valueOf('c'));
        System.out.println("a,b,,c,,".split(",").length + " " + "a1b2".split("1")[1] + " " + String.join("-", "a", "b", "c"));
    }
}
