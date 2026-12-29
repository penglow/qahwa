import java.util.*;
import java.util.stream.*;

// What a stream asks of collections that a program writes itself, and in which order.
public class OwnCollection {
    static class Numbers extends AbstractCollection<Integer> {
        final int n;

        Numbers(int n) {
            this.n = n;
        }
        public int size() {
            System.out.print("size ");
            return n;
        }
        public Iterator<Integer> iterator() {
            System.out.print("iterator ");
            return new Iterator<Integer>() {
                int i;

                public boolean hasNext() {
                    System.out.print("more ");
                    return i < n;
                }
                public Integer next() {
                    System.out.print("next ");
                    return ++i;
                }
            };
        }
    }
    static class Places extends AbstractList<Integer> {
        public int size() {
            System.out.print("size ");
            return 3;
        }
        public Integer get(int i) {
            System.out.print("get" + i + " ");
            return i;
        }
    }
    static class Quick extends Places implements RandomAccess { }

    static void all(Collection<Integer> c) {
        System.out.println(c.stream().collect(() -> {
            System.out.print("supplier ");
            return new ArrayList<Integer>();
        }, (list, x) -> list.add(x), (a, b) -> { }));
        System.out.println(c.stream().count());
        System.out.println(c.stream().filter(x -> x > 1).count());
        System.out.println(c.stream().toArray(n -> {
            System.out.print("array ");
            return new Integer[n];
        }).length);
        System.out.println(c.stream().anyMatch(x -> x == 2));
        System.out.println(c.stream().findFirst());
        Iterator<Integer> it = c.stream().iterator();
        System.out.print("made ");
        while (it.hasNext()) it.next();
        System.out.println();
        System.out.println(Stream.concat(c.stream(), Stream.of(1)).map(x -> x + 1).toList());
        System.out.println(c.stream().sorted().limit(1).toList());
        System.out.println(c.stream().mapToInt(x -> x).sum());
        System.out.println(c.stream().skip(1).toList());
    }
    public static void main(String[] args) {
        all(new Numbers(3));
        all(new Numbers(0));
        all(new Places());
        all(new Quick());
        List<Integer> linked = new LinkedList<>(List.of(1, 2, 3));
        System.out.println(linked.reversed().stream().map(x -> x * 2).toList());
        System.out.println(Collections.unmodifiableList(linked).stream().skip(1).toList());
    }
}
