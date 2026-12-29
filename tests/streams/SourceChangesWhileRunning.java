import java.util.*;
public class SourceChangesWhileRunning {
    static class R extends AbstractList<Integer> implements RandomAccess {
        int n = 3;
        public int size() { return n; }
        public Integer get(int i) { return i; }
        public boolean add(Integer x) { modCount++; n++; return true; }
    }
    public static void main(String[] args) {
        try { ArrayDeque<Integer> d = new ArrayDeque<>(List.of(1, 2, 3)); d.forEach(x -> { System.out.println(x); d.add(9); }); } catch (RuntimeException e) { System.out.println(e); }
        try { Vector<Integer> v = new Vector<>(List.of(1, 2, 3)); v.forEach(x -> { System.out.println(x); if (x == 1) v.add(9); }); } catch (RuntimeException e) { System.out.println(e); }
        try { Vector<Integer> v = new Vector<>(List.of(1, 2, 3)); v.forEach(x -> { System.out.println(x); v.remove(0); }); } catch (RuntimeException e) { System.out.println(e); }
        try { R r = new R(); r.stream().forEach(x -> r.add(1)); System.out.println("no exception"); } catch (RuntimeException e) { System.out.println(e); }
    }
}
