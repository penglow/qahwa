import java.util.*;
class SplitSurrogateMore {
    static String show(String[] a) {
        StringBuilder b = new StringBuilder();
        for (String s : a) b.append('[').append(s.length()).append(':').append(s).append(']');
        return b.toString();
    }
    public static void main(String[] args) {
        String s = "a\ud83d\ude00b";
        System.out.println(show(s.split("(?<=..)")));
        System.out.println(show(s.split("(?<=.)")));
        System.out.println(show(s.split("(?<=.b)")));
        System.out.println(show(s.split("(?<=a.)")));
        System.out.println(show(s.split("(?<=\ud83d\ude00)")));
        System.out.println(show(s.split("\ud83d.")));
        System.out.println(show("ab".split("(?<=..)")));
        System.out.println(show("aaa".split("(?<=a+)")));
        System.out.println(show("abbb".split("(?<=ab+)")));
    }
}
