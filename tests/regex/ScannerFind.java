import java.util.*;
public class ScannerFind {
    public static void main(String[] args) {
        Scanner s = new Scanner("hello world");
        System.out.println(s.findInLine("wor"));
        s = new Scanner("ab,cd");
        s.useDelimiter(",");
        System.out.println(s.next() + s.next());
        s = new Scanner("one two");
        System.out.println(s.next("[a-z]+"));
        s.skip("\\s+");
        System.out.println(s.next());
    }
}
