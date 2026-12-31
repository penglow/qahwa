import java.util.regex.*;
public class Backref {
    public static void main(String[] args) {
        System.out.println(Pattern.compile("(a)\\1").matcher("aa").matches());
        System.out.println(Pattern.compile("(?<x>a)\\k<x>").matcher("aa").matches());
    }
}
