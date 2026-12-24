// A generic list of boxed integers: add, get, set, for-each.
import java.util.ArrayList;
import java.util.List;

public class ArrayListSum {
    public static void main(String[] args) {
        long sum = 0;
        for (int round = 0; round < 25; round++) {
            List<Integer> list = new ArrayList<>();
            for (int i = 0; i < 100_000; i++) list.add(i ^ round);
            for (int i = 0; i < list.size(); i += 2) list.set(i, list.get(i) + 1);
            for (int value : list) sum += value;
        }
        System.out.println(sum);
    }
}
