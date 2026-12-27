/** The end of iterators over lists of the program: the JDK catches what `get` throws. */
import java.util.*;
class ListEnds {
    static class A extends AbstractList<Integer> {
        int n = 2; boolean bump;
        void grow() { modCount++; }
        public Integer get(int i) { if (bump) modCount++; if (i < 0 || i >= n) throw new IndexOutOfBoundsException("mine " + i); return i; }
        public int size() { return 3; }
        public Integer set(int i, Integer v) { if (bump) modCount++; throw new IndexOutOfBoundsException("set " + i); }
        public void add(int i, Integer v) { throw new IndexOutOfBoundsException("add " + i); }
        public Integer remove(int i) { throw new IndexOutOfBoundsException("remove " + i); }
    }
    static class B extends AbstractSequentialList<Integer> {
        final int kind; B(int k) { kind = k; }
        public int size() { return 3; }
        public ListIterator<Integer> listIterator(int i) {
            if (kind == 1) throw new NoSuchElementException("list");
            return new ListIterator<Integer>() {
                public boolean hasNext() { return true; }
                public Integer next() { if (kind == 2) return 7; throw new NoSuchElementException("next"); }
                public boolean hasPrevious() { return true; }
                public Integer previous() { return 1; }
                public int nextIndex() { return 1; }
                public int previousIndex() { return 1; }
                public void remove() { throw new NoSuchElementException("remove"); }
                public void set(Integer e) { throw new NoSuchElementException("set"); }
                public void add(Integer e) { throw new NoSuchElementException("add"); }
            };
        }
    }
    static class S extends AbstractList<String> {
        public String get(int i) { return "x".substring(i) + "abc".charAt(i); }
        public int size() { return 5; }
    }
    static void run(int k) {
        A a = new A(); B b = new B(k >= 20 ? k / 10 - 1 : 0);
        ListIterator<Integer> it = a.listIterator();
        Iterator<Integer> i2 = a.iterator();
        switch (k) {
            case 0: i2.next(); i2.next(); i2.next(); break;
            case 1: it.next(); it.next(); it.next(); break;
            case 2: it.previous(); break;
            case 3: it.next(); it.set(1); break;
            case 4: it.add(1); break;
            case 5: it.next(); it.remove(); break;
            case 6: i2.next(); i2.remove(); break;
            case 7: i2.next(); i2.next(); a.bump = true; i2.next(); break;
            case 8: it.next(); it.next(); a.bump = true; it.next(); break;
            case 9: a.bump = true; it.previous(); break;
            case 10: it.next(); a.bump = true; it.set(4); break;
            case 11: for (String s : new S()) System.out.println(s); break;
            case 12: Arrays.asList(1).iterator().next(); Iterator<Integer> j = Arrays.asList(1).iterator(); j.next(); j.next(); break;
            case 13: ListIterator<Integer> l = Arrays.asList(1).listIterator(); l.previous(); break;
            case 14: ListIterator<Integer> m = Arrays.asList(1).listIterator(1); m.next(); break;
            case 15: a.indexOf(9); break;
            case 16: a.lastIndexOf(9); break;
            case 17: a.toArray(); break;
            case 18: new S().hashCode(); break;
            case 19: a.subList(1, 3).get(1); break;
            case 20: case 30: b.get(1); break;
            case 21: case 31: b.set(1, 1); break;
            case 22: case 32: b.add(1, 1); break;
            case 23: case 33: b.remove(1); break;
            case 24: case 34: b.addAll(1, List.of(1)); break;
            case 25: case 35: b.iterator().next(); break;
            case 26: a.subList(0, 3).iterator().next(); ListIterator<Integer> o = a.subList(0, 3).listIterator(3); o.previous(); break;
            case 27: Iterator<Integer> p = a.subList(1, 3).iterator(); p.next(); p.next(); break;
        }
    }
    public static void main(String[] x) {
        for (int k = 0; k < 36; k++) { System.out.println("== " + k); try { run(k); } catch (Exception e) { e.printStackTrace(System.out); } }
    }
}
