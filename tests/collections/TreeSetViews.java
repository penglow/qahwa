import java.util.Iterator;
import java.util.NavigableSet;
import java.util.TreeSet;

/** Ranges of a `TreeSet`, the descending view, nested views and changes through them. */
class TreeSetViews {
    public static void main(String[] args) {
        TreeSet<Integer> s = new TreeSet<>();
        for (int i = 10; i <= 70; i += 10) s.add(i);

        NavigableSet<Integer> head = (NavigableSet<Integer>) s.headSet(40);
        NavigableSet<Integer> headIn = s.headSet(40, true);
        NavigableSet<Integer> tail = (NavigableSet<Integer>) s.tailSet(40);
        NavigableSet<Integer> tailOut = s.tailSet(40, false);
        NavigableSet<Integer> sub = (NavigableSet<Integer>) s.subSet(20, 60);
        NavigableSet<Integer> subOpen = s.subSet(20, false, 60, true);
        NavigableSet<Integer> subBoth = s.subSet(20, true, 60, true);
        System.out.println("head " + head + " in " + headIn);
        System.out.println("tail " + tail + " out " + tailOut);
        System.out.println("sub " + sub + " open " + subOpen + " both " + subBoth);
        System.out.println("endpoints " + head.contains(40) + " " + headIn.contains(40) + " " + tail.contains(40) + " " + tailOut.contains(40));
        System.out.println("sub endpoints " + sub.contains(20) + " " + sub.contains(60) + " " + subOpen.contains(20) + " " + subOpen.contains(60));
        System.out.println("sub first last " + sub.first() + " " + sub.last());

        System.out.println("nested " + sub.tailSet(30) + " " + sub.headSet(50, true) + " " + headIn.tailSet(20, false));
        System.out.println("descending " + s.descendingSet() + " " + sub.descendingSet());
        System.out.println("desc nested " + s.descendingSet().headSet(40, true) + " " + sub.descendingSet().tailSet(40, false));
        System.out.println("empty range " + s.subSet(30, 30) + " " + s.subSet(30, false, 30, false) + " " + s.subSet(30, true, 30, true));

        Iterator<Integer> down = s.descendingIterator();
        StringBuilder descending = new StringBuilder();
        while (down.hasNext()) descending.append(down.next()).append(' ');
        System.out.println("descendingIterator " + descending);

        sub.add(30);
        sub.add(50);
        System.out.println("after sub add " + s + " sub " + sub);
        System.out.println("view remove " + sub.remove(40) + " " + s);
        System.out.println("head remove " + head.remove(20) + " " + s);
        System.out.println("tail add " + tail.add(90) + " " + s);
        sub.clear();
        System.out.println("after sub clear " + s + " " + sub + " head " + head + " tail " + tail);

        try {
            sub.add(10);
        } catch (IllegalArgumentException ex) {
            System.out.println("sub add outside " + ex.getClass().getSimpleName());
        }
        try {
            head.add(40);
        } catch (IllegalArgumentException ex) {
            System.out.println("head add outside " + ex.getClass().getSimpleName());
        }
        try {
            tailOut.add(40);
        } catch (IllegalArgumentException ex) {
            System.out.println("tail add outside " + ex.getClass().getSimpleName());
        }
        System.out.println("queries outside " + sub.contains(10) + " " + headIn.contains(50) + " " + sub.floor(10) + " " + sub.ceiling(99));

        NavigableSet<Integer> desc = s.descendingSet();
        desc.add(45);
        desc.remove(70);
        System.out.println("after desc changes " + s + " desc " + desc);
        System.out.println("desc lower " + desc.lower(50) + " " + desc.floor(50) + " " + desc.ceiling(50) + " " + desc.higher(50));
        System.out.println("desc poll " + desc.pollFirst() + " " + desc.pollLast() + " " + s);
        System.out.println("desc sub " + desc.subSet(60, true, 20, false) + " " + desc.headSet(50, true) + " " + desc.tailSet(50, false));

        s.clear();
        System.out.println("after clear " + head + " " + headIn + " " + tail + " " + sub + " " + s.descendingSet());
    }
}
