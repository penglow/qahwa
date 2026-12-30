import java.util.Arrays;

public class RegexGroupsAndEdge {
    static void check(String label, java.util.function.Supplier<String> s) {
        try {
            System.out.println(label + "=" + s.get());
        } catch (Throwable t) {
            System.out.println(label + " EX=" + t.getClass().getName() + ":" + t.getMessage());
        }
    }

    public static void main(String[] args) {
        check("g0", () -> "abc123".replaceAll("\\d+", "[$0]"));
        check("g12", () -> "ab:12 cd:34".replaceAll("(\\w+):(\\d+)", "$2=$1"));
        check("gOptUnmatched", () -> "ac".replaceAll("(a)(b)?(c)", "$1[$2]$3"));
        check("g01", () -> "ab".replaceAll("(a)", "$01"));
        check("g10of2", () -> "ab".replaceAll("(a)(b)", "$10"));
        check("g11of11", () -> "abcdefghijk".replaceAll("(a)(b)(c)(d)(e)(f)(g)(h)(i)(j)(k)", "$11-$1-$01"));
        check("gEscDollar", () -> "ab".replaceAll("(a)", "\\$1=$1"));
        check("gEscSlash", () -> "ab".replaceAll("(a)", "\\\\$1"));
        check("gMissing", () -> "ab".replaceAll("(a)", "$2"));
        check("gMissingNoMatch", () -> "zz".replaceAll("(a)", "$5"));
        check("gTrailingDollar", () -> "a".replaceAll("a", "$"));
        check("gTrailingSlash", () -> "a".replaceAll("a", "\\"));
        check("gBadRef", () -> "a".replaceAll("a", "$x"));
        check("nullReplAllMatch", () -> "a".replaceAll("a", null));
        check("nullReplAllNoMatch", () -> "z".replaceAll("a", null));
        check("nullReplFirstMatch", () -> "a".replaceFirst("a", null));
        check("nullReplFirstNoMatch", () -> "z".replaceFirst("a", null));
        check("R_crlf", () -> Arrays.toString("a\r\nb\nc\rd\u0085e".split("\\R")));
        check("R_loop", () -> "a\r\n\r\nb".replaceAll("\\R+", "|"));
        check("R_replaceFirst", () -> "a\r\nb\nc".replaceFirst("\\R", "|"));
        check("ci_start", () -> "AbC abc".replaceAll("(?i)(a)(b)", "[$1$2]"));
        check("hv", () -> "a \tb\nc\r\nd".replaceAll("\\h+", "_").replaceAll("\\v+", "/"));
        check("quote", () -> "a.b*c+d".replaceAll("\\Q.b*\\E", "!"));
        check("AzZ", () -> "abc\n".replaceAll("\\A", "<").replaceAll("\\Z", ">").replaceAll("\\z", "#"));
        check("firstGroup", () -> "1-2-3".replaceFirst("(\\d)-(\\d)", "$2-$1"));
    }
}
