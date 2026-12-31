import java.util.regex.*;
public class Email {
    public static void main(String[] args) {
        Pattern p = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
        for (String s : new String[] {"a@b.co", "bad", "x.y@z.org", "@x.com"})
            System.out.println(s + " " + p.matcher(s).matches());
    }
}
