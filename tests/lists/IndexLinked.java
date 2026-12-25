import java.util.*;
class IndexLinked {
    public static void main(String[] args) {
        List<Integer> l = new LinkedList<>(List.of(1, 2, 3));
        System.out.println(l.get(2));
        l.remove(-1);
    }
}
