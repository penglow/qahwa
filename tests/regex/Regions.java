import java.util.regex.*;
public class Regions {
    public static void main(String[] args) {
        Matcher m = Pattern.compile("b+").matcher("abbc");
        m.region(1, 3);
        System.out.println(m.find() + " " + m.group() + " " + m.hitEnd());
        m.reset();
        System.out.println(m.lookingAt() + " " + Pattern.compile("a$").matcher("a").matches());
        Matcher e = Pattern.compile("a$").matcher("a");
        e.matches();
        System.out.println(e.requireEnd() + " " + e.hitEnd());
    }
}
