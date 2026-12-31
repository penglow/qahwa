import java.util.regex.*;
public class WrongClass {
    public static void main(String[] args) {
        try { Pattern.compile("[z-a]"); } catch (PatternSyntaxException e) { System.out.print(e.getMessage()); }
    }
}
