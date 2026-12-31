import java.util.regex.*;
public class CasePropAndErrors {
    public static void main(String[] args) {
        System.out.println(Pattern.compile("\\p{Lu}", Pattern.CASE_INSENSITIVE).matcher("\u03b1").matches());
        System.out.println(Pattern.compile("\\p{Ll}", Pattern.CASE_INSENSITIVE).matcher("A").matches());
        Matcher m1 = Pattern.compile("[^a]*").matcher("a\ud83d\ude00b").region(1, 2);
        System.out.println(m1.find() + " " + m1.group().length());
        Matcher m2 = Pattern.compile("[^a]*+").matcher("a\ud83d\ude00b").region(1, 2);
        System.out.println(m2.find() + " " + m2.group().length());
        for (String p : new String[] { "(?i", "(?>\\", "(?!\\", "(?<n", "(?i:\\x{" }) {
            try { Pattern.compile(p); }
            catch (PatternSyntaxException e) { System.out.println(e.getDescription() + " @" + e.getIndex()); }
        }
    }
}
