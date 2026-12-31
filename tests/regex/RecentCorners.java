import java.util.regex.*;
public class RecentCorners {
    public static void main(String[] args) {
        for (String p : new String[] { "a{1}*\t\tb", "\\p{L#}", "\tab\t[" }) {
            try { Pattern.compile(p, Pattern.COMMENTS); }
            catch (PatternSyntaxException e) { System.out.println(e.getMessage()); }
        }
        Matcher m = Pattern.compile("(?:(.){1,3}){2}").matcher("ABCD");
        System.out.println(m.find() + " " + m.group(1) + " " + m.start(1) + ":" + m.end(1));
        Matcher b = Pattern.compile("\\b{g}.").matcher("abcde");
        while (b.find()) System.out.println(b.start() + ":" + b.end());
    }
}
