// Uses: ArrayList, remove(int) vs remove(Object), Iterator remove
import java.util.*;
public class ListRemoval {
    public static void main(String[] args) {
        List<Integer> l = new ArrayList<>();
        for (int i = 10; i <= 100; i += 10) l.add(i);
        l.remove(2);
        l.remove(Integer.valueOf(50));
        System.out.println(l);
        Iterator<Integer> it = l.iterator();
        while (it.hasNext()) {
            if (it.next() % 20 == 0) it.remove();
        }
        System.out.println(l);
        l.add(1, 15);
        l.set(0, 5);
        System.out.println(l + " " + l.indexOf(70) + " " + l.contains(40));
        Collections.reverse(l);
        System.out.println(l);
        Collections.sort(l);
        System.out.println(l + " " + Collections.binarySearch(l, 70));
        try {
            for (Integer x : l) if (x == 15) l.add(1);
        } catch (ConcurrentModificationException e) {
            System.out.println("CME " + l.size());
        }
    }
}
