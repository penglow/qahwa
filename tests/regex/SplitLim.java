import java.util.*;
import java.util.regex.*;
public class SplitLim {
    public static void main(String[] args) {
        System.out.println(Arrays.toString("a,b,c".split(",", 2)));
        System.out.println(Arrays.toString(Pattern.compile(",").splitWithDelimiters("a,b", 0)));
        System.out.println(Arrays.toString("".split(",")));
    }
}
