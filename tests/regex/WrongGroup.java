import java.util.regex.*;
public class WrongGroup {
    public static void main(String[] args) {
        try { Pattern.compile(")"); } catch (PatternSyntaxException e) { System.out.print(e.getMessage()); }
    }
}
