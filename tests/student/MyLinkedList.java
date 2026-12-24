// Uses: hand-written linked list, iterator, Iterable, StringBuilder
import java.util.*;
public class MyLinkedList {
    static class IntList implements Iterable<Integer> {
        private class Node {
            int v; Node next;
            Node(int v) { this.v = v; }
        }
        private Node head, tail;
        void add(int v) {
            Node n = new Node(v);
            if (head == null) head = tail = n;
            else { tail.next = n; tail = n; }
        }
        void reverse() {
            Node prev = null, cur = head;
            tail = head;
            while (cur != null) { Node nx = cur.next; cur.next = prev; prev = cur; cur = nx; }
            head = prev;
        }
        public Iterator<Integer> iterator() {
            return new Iterator<Integer>() {
                Node at = head;
                public boolean hasNext() { return at != null; }
                public Integer next() { int v = at.v; at = at.next; return v; }
            };
        }
        public String toString() {
            StringBuilder b = new StringBuilder("[");
            for (int v : this) b.append(v).append(';');
            return b.append(']').toString();
        }
    }
    public static void main(String[] args) {
        IntList l = new IntList();
        for (int i = 1; i <= 7; i++) l.add(i * i);
        System.out.println(l);
        l.reverse();
        System.out.println(l);
        l.add(0);
        System.out.println(l);
    }
}
