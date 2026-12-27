import java.util.*;
import java.util.function.*;

/** Bulk and iteration methods that take lambdas. */
class ForEachFamily {
    static class Range implements Iterable<Integer> {
        final int from, to;
        Range(int from, int to) { this.from = from; this.to = to; }
        public Iterator<Integer> iterator() {
            return new Iterator<Integer>() {
                int next = from;
                public boolean hasNext() { return next < to; }
                public Integer next() {
                    if (next >= to) throw new NoSuchElementException();
                    return next++;
                }
            };
        }
    }
    static class Overridden extends Range {
        Overridden(int from, int to) { super(from, to); }
        @Override public void forEach(Consumer<? super Integer> action) {
            System.out.print("own ");
            for (int i = from; i < to; i++) action.accept(i * 10);
        }
    }

    public static void main(String[] args) {
        List<String> list = new ArrayList<>(List.of("a", "b", "c"));
        list.forEach(s -> System.out.print(s + " "));
        System.out.println();
        LinkedList<String> linked = new LinkedList<>(List.of("x", "y"));
        linked.forEach(s -> System.out.print(s.toUpperCase() + " "));
        System.out.println();
        new Range(1, 4).forEach(x -> System.out.print(x + " "));
        System.out.println();
        new Overridden(1, 3).forEach(x -> System.out.print(x + " "));
        System.out.println();
        List<Integer> nums = new ArrayList<>(List.of(1, 2, 3, 4, 5, 6));
        int[] visits = {0};
        boolean changed = nums.removeIf(n -> {
            visits[0]++;
            System.out.print("v" + n + " ");
            return n % 2 == 0;
        });
        System.out.println("-> " + changed + " " + nums + " visits " + visits[0]);
        LinkedList<Integer> lnums = new LinkedList<>(List.of(1, 2, 3, 4));
        System.out.println(lnums.removeIf(n -> n > 2) + " " + lnums);
        List<Integer> none = new ArrayList<>(List.of(1, 2, 3));
        System.out.println(none.removeIf(n -> n > 10) + " " + none);
        List<String> words = new ArrayList<>(List.of("a", "bb", "ccc"));
        words.replaceAll(s -> {
            System.out.print("r" + s + " ");
            return s.toUpperCase();
        });
        System.out.println("-> " + words);
        LinkedList<String> lwords = new LinkedList<>(List.of("p", "q"));
        lwords.replaceAll(s -> s + s);
        System.out.println(lwords);
        List<String> empty = new ArrayList<>();
        empty.replaceAll(s -> { System.out.print("never "); return s; });
        System.out.println("empty " + empty);
        Iterator<String> it = new ArrayList<>(List.of("1", "2", "3", "4")).iterator();
        System.out.print("first " + it.next() + " rest ");
        it.forEachRemaining(s -> System.out.print(s + " "));
        System.out.println("after " + it.hasNext());
        new ArrayList<String>().iterator().forEachRemaining(s -> System.out.print("never "));
        System.out.println();
        new Range(5, 7).iterator().forEachRemaining(x -> System.out.print("i" + x + " "));
        System.out.println();
        List<String> ls = new ArrayList<>(List.of("a", "b", "c", "d"));
        ListIterator<String> li = ls.listIterator();
        System.out.println(li.next() + " " + li.nextIndex() + " " + li.previousIndex());
        li.next();
        li.set("B");
        li.add("new");
        System.out.println(ls + " " + li.next() + " " + li.previous());
        li.remove();
        System.out.println(ls + " " + li.nextIndex() + " " + li.previousIndex());
        ListIterator<String> mid = ls.listIterator(2);
        while (mid.hasNext()) System.out.print(mid.next() + " ");
        System.out.println("| " + mid.previous());
        ls.listIterator(1).forEachRemaining(s -> System.out.print("f" + s + " "));
        System.out.println();
        ArrayList<Integer> sortable = new ArrayList<>(List.of(5, 3, 9, 1, 3));
        sortable.sort((a, b) -> a - b);
        System.out.println(sortable);
        sortable.sort((a, b) -> b - a);
        System.out.println(sortable);
        sortable.sort(null);
        System.out.println(sortable);
        List<String> stable = new ArrayList<>(List.of("bb", "a", "cc", "d", "ee"));
        stable.sort((a, b) -> a.length() - b.length());
        System.out.println(stable);
        LinkedList<String> ll = new LinkedList<>(List.of("z", "m", "a"));
        ll.sort(Comparator.reverseOrder());
        System.out.println(ll);
        List<String> unmod = List.of("q", "p");
        try {
            unmod.sort(Comparator.naturalOrder());
            System.out.println("sorted " + unmod);
        } catch (UnsupportedOperationException e) {
            System.out.println("unmod " + e.getClass().getSimpleName());
        }
    }
}
