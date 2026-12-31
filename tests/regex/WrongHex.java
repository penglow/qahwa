import java.util.regex.*;
public class WrongHex {
    public static void main(String[] args) {
        try { Pattern.compile("\\x{110000}"); } catch (PatternSyntaxException e) { System.out.print(e.getMessage()); }
    }
}
