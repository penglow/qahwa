import java.util.regex.*;
public class MatchToString {
    public static void main(String[] args) {
        Matcher m = Pattern.compile("a+").matcher("xaaay");
        m.find();
        System.out.println(m);
        System.out.println(m.hasMatch() + " " + Pattern.compile("a").matcher("b").hasMatch());
    }
}
