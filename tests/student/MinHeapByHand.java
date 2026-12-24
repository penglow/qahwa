// Uses: hand-written heap, ArrayList, swaps
import java.util.*;
public class MinHeapByHand {
    static class Heap {
        private final ArrayList<Integer> a = new ArrayList<>();
        void add(int v) {
            a.add(v);
            int i = a.size() - 1;
            while (i > 0 && a.get((i - 1) / 2) > a.get(i)) {
                Collections.swap(a, i, (i - 1) / 2);
                i = (i - 1) / 2;
            }
        }
        int removeMin() {
            int min = a.get(0);
            int last = a.remove(a.size() - 1);
            if (!a.isEmpty()) {
                a.set(0, last);
                int i = 0;
                while (true) {
                    int l = 2 * i + 1, r = l + 1, s = i;
                    if (l < a.size() && a.get(l) < a.get(s)) s = l;
                    if (r < a.size() && a.get(r) < a.get(s)) s = r;
                    if (s == i) break;
                    Collections.swap(a, i, s);
                    i = s;
                }
            }
            return min;
        }
    }
    public static void main(String[] args) {
        Heap h = new Heap();
        for (int v : new int[]{500, 3, 1000, 1000, -2, 77, 3, 0}) h.add(v);
        System.out.println(h.a);
        while (!h.a.isEmpty()) System.out.print(h.removeMin() + " ");
        System.out.println();
    }
}
