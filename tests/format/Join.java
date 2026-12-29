import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;

// String.join with both overloads, arrays, iterables, nulls and empty input.
class Join {
    public static void main(String[] args) {
        System.out.println("[" + String.join(",", "a", "b", "c") + "]");
        System.out.println("[" + String.join("", "a", "b") + "]");
        System.out.println("[" + String.join("-") + "]");
        String[] words = {"red", "green", "blue"};
        System.out.println("[" + String.join(" / ", words) + "]");
        System.out.println("[" + String.join(",", "a", null, "b") + "]");
        List<String> list = new ArrayList<>();
        list.add("one");
        list.add("two");
        list.add(null);
        System.out.println("[" + String.join(":", list) + "]");
        LinkedList<String> linked = new LinkedList<>(Arrays.asList("x", "y", "z"));
        System.out.println("[" + String.join("+", linked) + "]");
        System.out.println("[" + String.join(",", new ArrayList<String>()) + "]");
        System.out.println("[" + String.join(",", List.of("only")) + "]");
        System.out.println("[" + String.join("--", List.of("a", "b")) + "]");
        System.out.println("[" + String.join(",", new String[0]) + "]");
    }
}
