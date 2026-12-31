import java.util.regex.*;
public class GraphemeJdk {
    static void show(String p, String s) {
        try {
            Matcher m = Pattern.compile(p).matcher(s);
            System.out.print(p + " ~ " + s.replace("\r", "\\r").replace("\n", "\\n") + ":");
            int n = 0;
            while (m.find() && n < 8) { System.out.print(" [" + m.start() + "," + m.end() + "]"); n++; }
            System.out.println(" h=" + m.hitEnd() + " r=" + m.requireEnd());
        } catch (Throwable e) {
            System.out.println(p + " ~ " + s + " THREW " + e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }
    public static void main(String[] args) {
        show("\\b{g}\\w", "1a11a");
        show("\\b{g}.", "abcde");
        show("a|\\b{g}.", "abcde");
        show("\\b{g}..", "abcdef");
        show(".\\b{g}", "abcde");
        show("\\b{g}.", "ab\u0301cde");
        show("\\b{g}", "ab\u0301cde");
        show("\\b{g}a*", "ab");
        show("\\b{g}a*?", "aaa");
        show("a|\\b{g}", "aaa");
        show("\\b{g}[^a]", "\r,");
        Matcher fresh = Pattern.compile("\\b{g}\\w").matcher("1a11a");
        System.out.println("fresh find(1): " + fresh.find(1) + " [" + fresh.start() + "," + fresh.end() + "]");
        Matcher m2 = Pattern.compile("\\b{g}\\w").matcher("1a11a");
        System.out.println("after find: " + m2.find() + " " + m2.find(1) + " [" + m2.start() + "," + m2.end() + "]");
        for (boolean tb : new boolean[] { false, true }) {
            Matcher rm = Pattern.compile("\\b{g}").matcher("ae\u0301b").region(2, 4).useTransparentBounds(tb);
            System.out.print("reg tb=" + tb + ":");
            while (rm.find()) System.out.print(" [" + rm.start() + "," + rm.end() + "]");
            System.out.println(" h=" + rm.hitEnd() + " r=" + rm.requireEnd());
        }
        show("\\b{g}[^a]{0,2}x", "abc");
        show("\\b{g}.{0,2}(?<=a)", "bc");
    }
}
