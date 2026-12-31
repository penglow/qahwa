import java.util.regex.*;
public class Flags {
    public static void main(String[] args) {
        System.out.println(Pattern.compile("abc", Pattern.CASE_INSENSITIVE).matcher("ABC").matches());
        System.out.println(Pattern.compile("a b", Pattern.COMMENTS).matcher("ab").matches());
        System.out.println(Pattern.compile("a+", Pattern.LITERAL).matcher("a+").matches());
        System.out.println(Pattern.compile(".", Pattern.DOTALL).matcher("\n").matches());
        System.out.println(Pattern.compile("^b", Pattern.MULTILINE).matcher("a\nb").find());
    }
}
