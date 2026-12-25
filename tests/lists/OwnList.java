import java.util.*;

/** Lists that the program makes from the abstract classes. */
class OwnList {
    static class Squares extends AbstractList<Integer> {
        final int n;
        Squares(int n) { this.n = n; }
        @Override public Integer get(int i) { return i * i; }
        @Override public int size() { return n; }
    }
    static class Bag<E> extends AbstractCollection<E> {
        private final ArrayList<E> in = new ArrayList<>();
        @Override public Iterator<E> iterator() { return in.iterator(); }
        @Override public int size() { return in.size(); }
        @Override public boolean add(E e) { return in.contains(e) ? false : in.add(e); }
    }
    static class Loud<E> extends ArrayList<E> {
        @Override public boolean add(E e) { System.out.print("+" + e + " "); return super.add(e); }
    }
    public static void main(String[] args) {
        Squares s = new Squares(5);
        System.out.println(s + " " + s.contains(9) + " " + s.indexOf(16) + " " + s.subList(1, 3) + " " + s.hashCode() + " " + new ArrayList<>(s).equals(s));
        for (int x : s) System.out.print(x + " ");
        System.out.println(Collections.max(s));
        Bag<String> b = new Bag<>();
        System.out.println(b.add("a") + " " + b.add("a") + " " + b.addAll(List.of("b", "a", "c")) + " " + b + b.size() + b.contains("c") + b.remove("b") + b + b.isEmpty() + b.toArray().length);
        Loud<Integer> l = new Loud<>();
        l.add(1);
        l.addAll(List.of(2, 3));
        System.out.println(l);
        Collection<? extends Number> c = s;
        double sum = 0;
        for (Number n : c) sum += n.doubleValue();
        System.out.println(sum);
        s.set(0, 1);
    }
}
