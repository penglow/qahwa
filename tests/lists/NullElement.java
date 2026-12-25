import java.util.*;
class NullElement {
    public static void main(String[] args) {
        List<Integer> l = new ArrayList<>();
        l.add(3);
        l.add(null);
        int sum = 0;
        for (int x : l) { sum += x; System.out.println(sum); }
    }
}
