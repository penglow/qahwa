public class RegexLookAndBacktrack {
    public static void main(String[] args) {
        System.out.println("la=" + "a1 b2 c3".replaceAll("([a-z])(?=\\d)", "$1:"));
        System.out.println("nla=" + "a1 bx c3".replaceAll("([a-z])(?!\\d)", "$1!"));
        System.out.println("lb=" + "a1 b2".replaceAll("(?<=[a-z])(\\d)", "#$1"));
        System.out.println("nlb=" + "a1 22".replaceAll("(?<![a-z])(\\d)", "*$1"));
        System.out.println("capLa=" + "ab ac".replaceAll("a(?=(b))", "$1"));
        System.out.println("capNla=" + "ab ac".replaceAll("(a)(?!(b))", "$1[$2]"));
        System.out.println("empty=" + "ab".replaceAll("", "-"));
        System.out.println("emptyFirst=" + "ab".replaceFirst("", "-"));
        System.out.println("ciRange=" + "aBfG".replaceAll("(?i)[a-c]", "X"));
        System.out.println("optLoop=" + "aaab".replaceAll("(a)(b)?", "$1/$2;"));
        System.out.println("nested=" + "xy".replaceAll("((x)(y))", "$1|$2|$3"));
        System.out.println("surr=" + "\uD83D\uDE00!".replaceAll("!", "?"));
        System.out.println("surrDot=" + "a\uD83D\uDE00b".replaceAll(".", "[$0]"));
        System.out.println("surrEmpty=" + "a\uD83D\uDE00b".replaceAll("", "|"));
        System.out.println("q=" + "a(b)c".replaceAll("\\Q(b)\\E", "[$0]"));
        System.out.println("firstNoMatch=" + "xyz".replaceFirst("(\\d+)", "$1"));
        System.out.println("wordB=" + "foo_bar baz".replaceAll("\\b(\\w+)\\b", "<$1>"));
    }
}
