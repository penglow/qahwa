import java.util.regex.*;
public class Grapheme {
    public static void main(String[] args) {
        Matcher m = Pattern.compile("\\X").matcher("e\u0301x");
        while (m.find()) System.out.println(m.start() + " " + m.end() + " " + m.group().length());
        m = Pattern.compile("\\b{g}").matcher("ab");
        while (m.find()) System.out.print(m.start());
        System.out.println();
    }
}
