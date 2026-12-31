import java.util.regex.*;
public class Replace {
    public static void main(String[] args) {
        Matcher m = Pattern.compile("(\\w)").matcher("ab");
        System.out.println(m.replaceAll("[$1]"));
        StringBuffer sb = new StringBuffer();
        m = Pattern.compile("a").matcher("aba");
        while (m.find()) m.appendReplacement(sb, "x");
        m.appendTail(sb);
        System.out.println(sb);
    }
}
