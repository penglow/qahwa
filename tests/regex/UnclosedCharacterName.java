import java.util.regex.*;
public class UnclosedCharacterName {
    public static void main(String[] args) {
        for (String p : new String[] { "\\N{\\x", "\\N{abc", "\\N{", "\\N{\ud83d\ude00a" }) {
            try { Pattern.compile(p); }
            catch (PatternSyntaxException e) { System.out.println(e.getMessage()); }
        }
    }
}
