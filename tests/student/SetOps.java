// Uses: HashSet, TreeSet, set operations
import java.util.*;
public class SetOps {
    public static void main(String[] args) {
        Set<Integer> a = new HashSet<>();
        Set<Integer> b = new HashSet<>();
        for (int i = 0; i < 40; i += 3) a.add(i);
        for (int i = 0; i < 40; i += 4) b.add(i);
        Set<Integer> both = new HashSet<>(a);
        both.retainAll(b);
        Set<Integer> all = new HashSet<>(a);
        all.addAll(b);
        Set<Integer> only = new TreeSet<>(a);
        only.removeAll(b);
        System.out.println(both);
        System.out.println(all);
        System.out.println(only);
        System.out.println(a.contains(9) + " " + b.contains(9));
        System.out.println(a.add(3) + " " + a.add(100));
        Set<String> names = new HashSet<>();
        for (String n : new String[]{"zed", "amy", "bob", "amy", "carl"}) names.add(n);
        System.out.println(names.size() + " " + names);
    }
}
