import java.util.regex.*;
public class WrongRepeat {
    public static void main(String[] args) {
        try { Pattern.compile("a{2,1}"); } catch (PatternSyntaxException e) { System.out.print(e.getMessage()); }
    }
}
