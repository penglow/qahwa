import java.util.regex.*;
public class WrongProp {
    public static void main(String[] args) {
        try { Pattern.compile("\\p{Foo}"); } catch (PatternSyntaxException e) { System.out.print(e.getMessage()); }
    }
}
