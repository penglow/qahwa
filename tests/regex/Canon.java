import java.util.regex.*;
public class Canon {
    public static void main(String[] args) {
        System.out.println(Pattern.compile("\u00e9", Pattern.CANON_EQ).matcher("e\u0301").find());
        System.out.println(Pattern.compile("e\u0301", Pattern.CANON_EQ).matcher("\u00e9").find());
    }
}
