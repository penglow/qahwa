import java.util.regex.*;
public class Props {
    public static void main(String[] args) {
        System.out.println(Pattern.compile("\\p{L}+").matcher("Hi").matches());
        System.out.println(Pattern.compile("\\p{IsLatin}+").matcher("Hi").matches());
        System.out.println(Pattern.compile("\\p{InBasicLatin}+").matcher("Hi").matches());
        System.out.println(Pattern.compile("\\P{L}").matcher("1").matches());
        System.out.println(Pattern.compile("\\p{Alpha}").matcher("Z").matches());
    }
}
