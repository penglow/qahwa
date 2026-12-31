import java.util.*;
public class Csv {
    public static void main(String[] args) {
        System.out.println(Arrays.toString("a,b,,c".split(",", -1)));
        System.out.println(Arrays.toString("a,b,c,".split(",")));
        System.out.println(Arrays.toString("one two  three".split("\\s+")));
    }
}
