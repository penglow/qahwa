import java.util.regex.*;
public class WrongName {
    public static void main(String[] args) {
        try { Pattern.compile("(?<1a>x)"); } catch (PatternSyntaxException e) { System.out.print(e.getMessage()); }
    }
}
