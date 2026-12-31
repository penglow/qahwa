import java.util.regex.*;
public class Tokens {
    public static void main(String[] args) {
        Matcher m = Pattern.compile("[A-Za-z]+|\\d+").matcher("ab 12 cd");
        while (m.find()) System.out.println(m.group() + " " + m.start());
    }
}
