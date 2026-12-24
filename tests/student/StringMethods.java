// Uses: String methods
import java.util.*;
public class StringMethods {
    public static void main(String[] args) {
        String s = "  Hello, World!  ";
        String t = s.trim();
        System.out.println("[" + t + "]" + t.length());
        System.out.println(t.indexOf('o') + " " + t.lastIndexOf('o') + " " + t.indexOf("xyz"));
        System.out.println(t.substring(7) + "|" + t.substring(0, 5));
        System.out.println(t.toUpperCase() + t.toLowerCase());
        System.out.println(t.replace('l', 'L') + " " + t.contains("World"));
        System.out.println(t.startsWith("He") + " " + t.endsWith("?"));
        System.out.println("apple".compareTo("banana") + " " + "abc".compareTo("ab"));
        System.out.println("A".equalsIgnoreCase("a") + " " + String.join("/", "x", "y"));
        System.out.println(Arrays.toString("a,b,,c,,".split(",")));
        System.out.println('a' + 1);
        System.out.println((char) ('a' + 1) + "" + 'z' + 1 + 2);
        System.out.println(1 + 2 + "z" + 1 + 2);
        System.out.println(Integer.parseInt("-042") + Double.parseDouble("2.5"));
    }
}
