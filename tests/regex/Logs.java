import java.util.regex.*;
public class Logs {
    public static void main(String[] args) {
        Pattern p = Pattern.compile("^(\\d{4}-\\d{2}-\\d{2}) (\\w+) (.*)$");
        Matcher m = p.matcher("2026-12-30 INFO started");
        System.out.println(m.matches() + " " + m.group(1) + " " + m.group(2) + " " + m.group(3));
    }
}
