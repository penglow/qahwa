import java.util.regex.*;
public class SurrogateSplit {
    public static void main(String[] args) {
        Matcher m1 = Pattern.compile("(?<n>[a-c]\\W?)(?<!\\x{61})?", Pattern.CASE_INSENSITIVE).matcher("\r\nA\ud83d\ude00").region(2, 4);
        System.out.println(m1.find() + " " + m1.hitEnd() + " " + m1.requireEnd() + " " + m1.group());
        Matcher m2 = Pattern.compile("\\P{Digit}*?[^a]*+a*+", Pattern.UNICODE_CHARACTER_CLASS | Pattern.CASE_INSENSITIVE).matcher("\u4e2d a\ud83d\ude00").region(3, 4);
        System.out.println(m2.find() + " " + m2.hitEnd() + " " + m2.requireEnd() + " [" + m2.group() + "]");
        Matcher m3 = Pattern.compile("(?!a)?").matcher("b\ud83d\ude00").region(1, 1).useTransparentBounds(true);
        System.out.println(m3.find() + " " + m3.hitEnd() + " " + m3.requireEnd());
    }
}
