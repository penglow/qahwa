import java.util.regex.*;
public class Quote {
    public static void main(String[] args) {
        System.out.println(Pattern.quote("a+b"));
        System.out.println(Pattern.compile(Pattern.quote("a+b")).matcher("a+b").matches());
        System.out.println(Matcher.quoteReplacement("$1"));
    }
}
