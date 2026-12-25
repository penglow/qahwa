import java.util.*;
class NullLoop {
    static List<String> none;
    public static void main(String[] args) {
        for (String s : none) System.out.println(s);
    }
}
