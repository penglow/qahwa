import java.util.regex.*;
public class WrongFlag {
    public static void main(String[] args) {
        try { Pattern.compile("a", 0x200); } catch (IllegalArgumentException e) { System.out.println(e.getMessage()); }
    }
}
