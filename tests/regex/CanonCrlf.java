import java.util.regex.*;
import java.util.*;
public class CanonCrlf {
    public static void main(String[] args) {
        System.out.println(Arrays.toString(Pattern.compile("[^a]", Pattern.CANON_EQ).split("\r\nb", -1)));
        Matcher m = Pattern.compile("\\P{gc=Nd}{2}\\p{Cntrl}?+", Pattern.CANON_EQ).matcher("\u4e2d\r\n\ud83d\ude00\u00e9").region(1, 6);
        System.out.println(m.find() + " " + m.group().replace("\r", "\\r").replace("\n", "\\n"));
    }
}
