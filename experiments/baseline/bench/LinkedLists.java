// A linked list written by hand (generic, with an iterator) and java.util.LinkedList.
import java.util.Iterator;
import java.util.LinkedList;

public class LinkedLists {
    static class Chain<T> implements Iterable<T> {
        private class Node {
            T item;
            Node next;

            Node(T item, Node next) {
                this.item = item;
                this.next = next;
            }
        }

        private Node first;

        void push(T item) {
            first = new Node(item, first);
        }

        void reverse() {
            Node done = null;
            while (first != null) {
                Node rest = first.next;
                first.next = done;
                done = first;
                first = rest;
            }
            first = done;
        }

        @Override
        public Iterator<T> iterator() {
            return new Iterator<T>() {
                private Node at = first;

                @Override
                public boolean hasNext() {
                    return at != null;
                }

                @Override
                public T next() {
                    T item = at.item;
                    at = at.next;
                    return item;
                }
            };
        }
    }

    public static void main(String[] args) {
        long check = 0;
        for (int round = 0; round < 20; round++) {
            Chain<Integer> chain = new Chain<>();
            for (int i = 0; i < 50_000; i++) chain.push(i);
            chain.reverse();
            for (int value : chain) check = check * 3 + value;
            LinkedList<Integer> queue = new LinkedList<>();
            for (int i = 0; i < 50_000; i++) {
                queue.addLast(i);
                if (i % 3 == 0) check += queue.removeFirst();
            }
            for (int value : queue) check ^= value;
        }
        System.out.println(check);
    }
}
