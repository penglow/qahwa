/** The escapes \R, \h, \v, \Q..\E, \A, \z, \Z and the flag (?i) at the start. */
public class RegexEscapes {
    static String show(String s) {
        if (s == null) return "null";
        StringBuilder b = new StringBuilder("\"");
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= 32 && c < 127 && c != '\\' && c != '"') b.append(c);
            else b.append(String.format("\\u%04x", (int) c));
        }
        return b.append('"').toString();
    }

    static void t(String name, java.util.function.Supplier<Object> r) {
        try {
            Object v = r.get();
            System.out.println(name + ": " + (v instanceof String ? show((String) v) : v));
        } catch (Throwable e) {
            System.out.println(name + " !! " + e.getClass().getName() + ": " + e.getMessage());
        }
    }

    static void all(String s, String re, String by) {
        t("all " + show(s) + " /" + show(re) + "/ " + show(by), () -> s.replaceAll(re, by));
        t("first " + show(s) + " /" + show(re) + "/ " + show(by), () -> s.replaceFirst(re, by));
    }

    static void matches(String s, String re) {
        t("matches " + show(s) + " /" + show(re) + "/", () -> s.matches(re));
    }

    public static void main(String[] args) {
        String[] lines = {"\n", "\r", "\r\n", "\u000b", "\f", "\u0085", "\u2028", "\u2029"};
        for (String x : lines) {
            all(x, "\\R", "X");
            matches(x, "\\R");
            matches(x + x, "\\R\\R");
        }
        all("a\r\nb\rc\nd\u0085e\u2028f\u2029g", "\\R", "|");
        all("\r\n", "\\R\\R", "X");
        all("\r\n\n", "\\R\\R", "X");
        all("\n\r\n", "\\R\\R", "X");
        all("\r\n\r\n", "\\R\\R", "X");
        all("\r\n", "\\R+", "X");
        all("\r\nx", "\\R*", "X");
        all("\r\n", "\\R$", "X");
        all("\r\n", "^\\R", "X");
        all("\r\n", "(\\R)\\R", "<$1>");
        all("\r\n", "\\R(\\R)", "<$1>");
        all("\r\n\n", "(\\R)(\\R)?", "<$1:$2>");
        matches("\r\n", "\\R\\R");
        all("a b\tc\u00a0d\u1680e\u180ef\u2000g\u200ah\u202fi\u205fj\u3000k", "\\h", "|");
        all("a b\tc\u00a0d\u1680e\u180ef\u2000g\u200ah\u202fi\u205fj\u3000k", "\\H", "|");
        all("a\nb\u000bc\fd\re\u0085f\u2028g\u2029h", "\\v", "|");
        all("a\nb\u000bc\fd\re\u0085f\u2028g\u2029h", "\\V", "|");
        matches("\u2003", "\\h");
        matches("\u2028", "\\v");
        matches("\u2003", "\\H");
        matches("\u2028", "\\V");
        matches("\u2003", "[\\h]");
        matches("\u2028", "[\\v]");
        matches("\u2003", "[^\\h]");
        matches("\u2028", "[^\\v]");
        all("a b\tc\u00a0d", "\\h+", "|");
        all("a\nb\u2028c", "\\v+", "|");
        all("a\nb\rc", "[\\v]", "|");
        all("a+b.c[d]e*f?g(h)i{j}k|l\\m^n$o", "\\Q+b.c[d]e*f?g(h)i{j}k|l\\m^n$o\\E", "<$0>");
        all("a.bb", "\\Qa.b\\E+", "<$0>");
        all("abbb", "\\Qab\\E+", "<$0>");
        all("abab", "\\Qab\\E+", "<$0>");
        all("(a)b", "\\Q(a)\\E(b)", "<$1>");
        all("a+b", "\\Q+\\E", "X");
        all("abc", "\\Qabc", "X");
        all("abc", "\\Q\\E", "X");
        matches("", "\\Q\\E");
        matches("a.b", "\\Qa.b\\E");
        matches("axb", "\\Qa.b\\E");
        matches("a%b", "\\Qa%b\\E");
        matches("\u00e9", "\\Q\u00e9\\E");
        {
            String[] texts = {"a", "a\n", "a\r", "a\r\n", "a\u0085", "a\u2028", "a\u2029", "a\n\n", "", "ab"};
            for (String s : texts) {
                all(s, "\\Aa", "<$0>");
                all(s, "a\\z", "<$0>");
                all(s, "a\\Z", "<$0>");
                all(s, "\\z", "<$0>");
                all(s, "\\Z", "<$0>");
                all(s, "\\A", "<$0>");
            }
        }
        {
            String[] pats = {"(?i)a", "(?i)A", "(?i)ab", "(?i)[a-c]", "(?i)[A-C]", "(?i)[^a]", "(?i)[a-z]+", "(?i)[A-Z]+",
                "(?i)\\w", "(?i)\\W", "(?i)\\bA\\b", "(?i)(a)", "(?i)a|b", "(?i)\\Qa\\E", "(?i)a{2}", "(?i)\\u0061", "(?i)"};
            String[] ss = {"a", "A", "B", "b", "z", "Z", "_", "[", "\u00c4", "\u00e4", "aB", "AB", "ab", "1", "", "x"};
            for (String p : pats) {
                for (String s : ss) matches(s, p);
            }
        }
        all("aAbB", "(?i)(a)(b)", "<$1:$2>");
        all("aAbB", "(?i)[^a]", "-");
        all("aAbB", "(?i)\\Qab\\E", "-");
        all("aA", "(?i)a", "X");
        matches("\u00c4", "(?i)\u00e4");
        matches("a", "(?i)[A-Z]");
        matches("A", "(?i)[a-z]");
        matches("A", "(?i)[Z-a]");
        matches("B", "(?i)[^Z-a]");
        matches("b", "(?i)[\\x41-\\x43]");
        t("group flag", () -> "aA".replaceAll("(?i)(a)", "X"));
    }
}
