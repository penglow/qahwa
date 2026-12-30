/** Groups in the replacements of replaceAll and replaceFirst, and groups inside loops and lookarounds. */
public class RegexGroups {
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
        t("all " + show(s) + " /" + re + "/ " + show(by), () -> s.replaceAll(re, by));
        t("first " + show(s) + " /" + re + "/ " + show(by), () -> s.replaceFirst(re, by));
    }

    public static void main(String[] args) {
        all("ab", "(a)(b)", "$1-$2");
        all("ab", "(a)(b)", "$12");
        all("ab", "(a)(b)", "$21");
        all("ab", "(a)(b)", "$10");
        all("ab", "(a)(b)", "$20");
        all("ab", "(a)(b)", "$03");
        all("ab", "(a)(b)", "$09");
        all("ab", "(a)(b)", "$01");
        all("ab", "(a)(b)", "$001");
        all("ab", "(a)(b)", "$012");
        all("ab", "(a)(b)", "$0012");
        all("ab", "(a)(b)", "$000");
        all("ab", "(a)(b)", "$00");
        all("ab", "(a)(b)", "$0$1$2");
        all("abc", "(a)(b)", "$01");
        all("abc", "a", "$01");
        all("ab", "(a)(b)", "$1x$2$0");
        all("ab", "(a)|(b)", "<$1:$2>");
        all("ba", "(a)|(b)", "<$1:$2>");
        all("b", "(a)?b", "<$1>");
        all("b", "(a)*b", "<$1>");
        all("aab", "(a)*b", "<$1>");
        all("aba", "(a(b)?)+", "<$1:$2>");
        all("abab", "(a(b)?)+", "<$1:$2>");
        all("aa", "(a*)*", "<$1>");
        all("aa", "(a*)+", "<$1>");
        all("aa", "((a)*)*", "<$1:$2>");
        all("aa", "(a?)+", "<$1>");
        all("aa", "(a|)+", "<$1>");
        all("aa", "(|a)+", "<$1>");
        all("ab", "(a|ab)*", "<$1>");
        all("ab", "(a|ab)*?", "<$1>");
        all("ab", "(a|b)?b", "<$1>");
        all("aab", "(a|aa)+", "<$1>");
        all("aab", "(a|aa)+?b", "<$1>");
        all("aaa", "(a)*?", "<$1>");
        all("aaa", "(a)*?b?", "<$1>");
        all("ab", "(?=(b))", "<$1>");
        all("ab", "(?=(a))a", "<$1>");
        all("ab", "(?!(b))a", "<$1>");
        all("ab", "(?!x(a))a", "<$1>");
        all("ab", "(?<=(a))b", "<$1>");
        all("abb", "(?<=(a|ab))b", "<$1>");
        all("ab", "(?<!(x)(a))b", "<$1>");
        all("a", "(?=(a))?", "<$1>");
        all("ab", "(a(?=(b)))b", "<$1:$2>");
        all("ab", "(a)(?=(b))b", "<$1:$2>");
        all("ab", "(a)(?!(c))b", "<$1:$2>");
        all("ab", "(a)|(?=(b))b", "<$1:$2>");
        all("a", "(?:(a)|(?!(b))a)", "<$1:$2>");
        all("a", "(?=(a))?a", "<$1>");
        all("xa", "(?!(x))a?", "<$0:$1>");
        all("xaa", "(?!(x))b|a", "<$0:$1>");
        all("xa", "(?=(x))a|a", "<$0:$1>");
        all("xa", "(?=(x))b|a", "<$0:$1>");
        all("ab", "(?=(a)b|a)x|ab", "<$0:$1>");
        all("xa", "(?=(?!(x))a)b|a", "<$0:$1>");
        all("aab", "(?:(?=(a))a)+x|b", "<$0:$1>");
        all("ab", "(?<=(a))x|c", "<$0:$1>");
        all("xa", "(?!(?=(x))x)a|b", "<$0:$1>");
        all("a\u0000b", "(a)(b)", "$1-$2");
        all("\u00e9", "(\u00e9)", "<$1>");
        all("\ud83d\ude00", "(.)", "<$1:$1>");
        all("ab", "(a)(b)", "\\$1");
        all("ab", "(a)(b)", "\\\\$1");
        all("ab", "(a)(b)", "\\\\\\$1");
        all("ab", "(a)(b)", "a\\$1b");
        all("ab", "(a)(b)", "\\q$1");
        all("ab", "(a)(b)", "$$1");
        all("ab", "(a)(b)", "$");
        all("ab", "(a)(b)", "\\");
        all("ab", "(a)(b)", "$x");
        all("ab", "(a)(b)", "$-1");
        all("ab", "(a)(b)", "$3");
        all("ab", "(a)(b)", "$9");
        all("ab", "(a)(b)", "$99");
        all("ab", "(a)(b)", "$3$1");
        all("ab", "(a)(b)", "$1$3");
        all("ab", "a", "$1");
        all("ab", "(a)(b)", "$12$21");
        all("ab", "(a)(b)", "$0123");
        all("ab", "x", "$3");
        all("ab", "x", "$");
        all("ab", "x", "\\");
        all("ab", "x", "${x}");
        all("ba", "(a)(b)", "$2");
        all("ba", "(a)(b)", "$1$2");
        t("null replacement match", () -> "ab".replaceAll("b", null));
        t("null replacement no match", () -> "ab".replaceAll("z", null));
        t("null first", () -> "ab".replaceFirst("z", null));
        t("null regex", () -> "ab".replaceAll(null, "$1"));
    }
}
