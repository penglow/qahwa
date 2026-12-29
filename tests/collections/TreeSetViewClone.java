import java.util.*;
public class TreeSetViewClone {
    public static void main(String[] args) {
        TreeSet<Integer> a = new TreeSet<>(List.of(1, 2, 3));
        TreeSet<Integer> c = (TreeSet<Integer>) ((TreeSet<Integer>) a.headSet(3)).clone();
        c.remove(1);
        System.out.println(a + " " + c);
    }
}
