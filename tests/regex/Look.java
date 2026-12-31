import java.util.regex.*;
public class Look {
    public static void main(String[] args) {
        System.out.println(Pattern.compile("a(?=b)").matcher("ab").find());
        System.out.println(Pattern.compile("(?<=a)b").matcher("ab").find());
        System.out.println(Pattern.compile("(?>a+)a").matcher("aaa").matches());
    }
}
