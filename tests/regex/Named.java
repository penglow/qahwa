import java.util.regex.*;
public class Named {
    public static void main(String[] args) {
        Matcher m = Pattern.compile("(?<word>\\w+)").matcher("Hi");
        System.out.println(m.find() + " " + m.start("word") + " " + m.group("word"));
        System.out.println(m.replaceFirst("${word}!"));
    }
}
