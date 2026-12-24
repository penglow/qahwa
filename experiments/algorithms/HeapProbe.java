import java.util.*;

/** PriorityQueue iteration order against a textbook array heap. */
public class HeapProbe {
    static final List<Integer> h = new ArrayList<>();
    static void up(int i, int x) {
        while (i > 0 && x < h.get((i - 1) / 2)) { h.set(i, h.get((i - 1) / 2)); i = (i - 1) / 2; }
        h.set(i, x);
    }
    static void down(int i, int x) {
        for (int c; (c = 2 * i + 1) < h.size(); i = c) {
            if (c + 1 < h.size() && h.get(c + 1) < h.get(c)) c++;
            if (x <= h.get(c)) break;
            h.set(i, h.get(c));
        }
        h.set(i, x);
    }
    static void removeAt(int i) {
        int last = h.remove(h.size() - 1);
        if (i == h.size()) return;
        down(i, last);
        if (h.get(i) == last) up(i, last);
    }
    public static void main(String[] args) {
        Random r = new Random(7);
        int bad = 0;
        for (int round = 0; round < 5000; round++) {
            List<Integer> start = new ArrayList<>();
            if (round % 2 == 0) for (int i = r.nextInt(30); i > 0; i--) start.add(r.nextInt(50));
            var q = new PriorityQueue<Integer>(start);
            h.clear(); h.addAll(start);
            for (int i = h.size() / 2 - 1; i >= 0; i--) down(i, h.get(i));
            for (int op = 0; op < 60; op++) {
                int x = r.nextInt(50), kind = r.nextInt(5);
                if (kind == 0 && !h.isEmpty()) { q.poll(); removeAt(0); }
                else if (kind == 1) { q.remove(x); if (h.contains(x)) removeAt(h.indexOf(x)); }
                else { q.add(x); h.add(x); up(h.size() - 1, x); }
                if (!new ArrayList<>(q).equals(h)) { bad++; break; }
            }
        }
        System.out.println("PriorityQueue vs array heap (list constructor, add, poll, remove): 5000 histories, " + bad + " order mismatches");
    }
}
