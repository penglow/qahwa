import java.util.regex.*;
public class WrongEscape {
    public static void main(String[] args) {
        try { Pattern.compile("\\"); } catch (PatternSyntaxException e) { System.out.print(e.getMessage()); }
    }
}
