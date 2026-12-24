// Uses: LinkedList, ListIterator, deque methods
import java.util.*;
public class LinkedListDeque {
    public static void main(String[] args) {
        LinkedList<String> l = new LinkedList<>();
        l.add("b");
        l.addFirst("a");
        l.addLast("c");
        l.push("z");
        System.out.println(l);
        System.out.println(l.getFirst() + l.getLast() + l.peek());
        System.out.println(l.pop() + " " + l.pollLast() + " " + l);
        ListIterator<String> it = l.listIterator();
        while (it.hasNext()) {
            String s = it.next();
            it.add(s.toUpperCase());
        }
        System.out.println(l);
        while (it.hasPrevious()) System.out.print(it.previous());
        System.out.println();
        System.out.println(l.indexOf("B") + " " + l.size());
    }
}
