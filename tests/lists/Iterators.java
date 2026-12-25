import java.util.*;

/** `Iterator` and `ListIterator` of both lists. */
class Iterators {
    static void walk(List<Integer> l) {
        for (int i = 0; i < 6; i++) l.add(i);
        for (Iterator<Integer> i = l.iterator(); i.hasNext(); ) if (i.next() % 2 == 0) i.remove();
        System.out.println(l);
        ListIterator<Integer> i = l.listIterator();
        while (i.hasNext()) {
            int at = i.nextIndex(), x = i.next();
            if (x == 3) { i.set(30); i.add(31); i.add(32); }
            System.out.print(at + ":" + x + " ");
        }
        while (i.hasPrevious()) {
            int at = i.previousIndex(), x = i.previous();
            if (x == 31) i.remove();
            if (x == 1) i.add(0);
            System.out.print(at + ":" + x + " ");
        }
        System.out.println(l + " " + i.nextIndex());
        ListIterator<Integer> m = l.listIterator(2);
        System.out.println(m.previous() + " " + m.next() + " " + m.next());
    }
    static void skipLast(List<Integer> l) {
        for (int i = 0; i < 4; i++) l.add(i);
        for (Integer x : l) if (x == 2) l.remove(x);
        System.out.println(l);
    }
    public static void main(String[] args) {
        walk(new ArrayList<>());
        walk(new LinkedList<>());
        skipLast(new ArrayList<>());
        skipLast(new LinkedList<>());
    }
}
