// Two labels with the same hash, falling through, and switch expressions (JLS 14.11).
class SwitchOnString {
    static final String KEY = "k" + 1;

    static int old(String s) {
        int n = 0;
        switch (s) {
            case "Aa": n += 1;
            case "BB": n += 10; break;
            case "": n = 5; break;
            default: n = -1;
            case KEY: n += 100;
        }
        return n;
    }

    static String modern(String s) {
        return switch (s) { case "one", "two" -> "small"; case "many" -> { String t = s + s; yield t; } default -> "?" + s; };
    }

    public static void main(String[] args) {
        for (String s : new String[] { "Aa", "BB", "", "C#", "k1", "x" }) System.out.println(old(s));
        for (String s : new String[] { "one", "two", "many", "none" }) System.out.println(modern(s));
    }
}
