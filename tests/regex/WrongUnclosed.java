import java.util.regex.*;
public class WrongUnclosed {
    public static void main(String[] args) {
        try { Pattern.compile("("); } catch (PatternSyntaxException e) { System.out.print(e.getMessage()); }
    }
}
