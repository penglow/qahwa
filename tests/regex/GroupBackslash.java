import java.util.regex.*;
public class GroupBackslash {
    public static void main(String[] args) {
        for (String p : new String[] { "(?", "[[a-", "(b?\\", "a\\" }) {
            try { Pattern.compile(p); }
            catch (PatternSyntaxException e) { System.out.println(e.getDescription() + " @" + e.getIndex()); }
        }
    }
}
