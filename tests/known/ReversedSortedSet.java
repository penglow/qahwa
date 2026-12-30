import java.util.*;
class ReversedSortedSet {
    static class S extends AbstractSet<Integer> implements SortedSet<Integer> {
        final SortedSet<Integer> t;
        S(SortedSet<Integer> t) { this.t = t; }
        public Comparator<? super Integer> comparator() { return t.comparator(); }
        public SortedSet<Integer> subSet(Integer a, Integer b) { return new S(t.subSet(a, b)); }
        public SortedSet<Integer> headSet(Integer a) { return new S(t.headSet(a)); }
        public SortedSet<Integer> tailSet(Integer a) { return new S(t.tailSet(a)); }
        public Integer first() { return t.first(); }
        public Integer last() { return t.last(); }
        public Iterator<Integer> iterator() { return t.iterator(); }
        public int size() { return t.size(); }
        public boolean add(Integer x) { return t.add(x); }
        public boolean remove(Object x) { return t.remove(x); }
        public boolean contains(Object x) { return t.contains(x); }
    }
    public static void main(String[] args) {
        S s = new S(new TreeSet<>());
        s.add(1); s.add(2);
        System.out.println(s.reversed());
    }
}
