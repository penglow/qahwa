import java.util.*;
class ChangedInLoop {
    public static void main(String[] args) {
        List<String> l = new ArrayList<>(List.of("a", "b", "c"));
        for (String s : l) {
            System.out.println(s);
            if (s.equals("a")) l.remove(s);
        }
    }
}
