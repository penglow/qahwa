import java.util.regex.*;
public class Dates {
    public static void main(String[] args) {
        Pattern p = Pattern.compile("(?<y>\\d{4})-(?<m>\\d{2})-(?<d>\\d{2})");
        Matcher m = p.matcher("on 2026-12-30.");
        System.out.println(m.find() + " " + m.group("y") + m.group("m") + m.group("d"));
    }
}
