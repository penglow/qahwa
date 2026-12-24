import java.util.*;

/** LinkedHashMap access order, TreeMap comparator calls (put/get), ArrayDeque and PriorityQueue toString. */
public class MapOrderProbe {
    static List<String> log = new ArrayList<>();
    static int cmp(Integer a, Integer b) { log.add(a + "," + b); return Integer.compare(a, b); }

    // Textbook red-black tree (CLRS insertion).
    static final class N { Integer k; N l, r, p; boolean red; N(Integer k, N p) { this.k = k; this.p = p; } }
    static N root;
    static void rotate(N x, boolean left) {
        N y = left ? x.r : x.l, mid = left ? y.l : y.r;
        if (left) { x.r = mid; y.l = x; } else { x.l = mid; y.r = x; }
        if (mid != null) mid.p = x;
        y.p = x.p; if (x.p == null) root = y; else if (x.p.l == x) x.p.l = y; else x.p.r = y; x.p = y;
    }
    static boolean find(Integer k, boolean put) {
        if (root == null) { if (put) { cmp(k, k); root = new N(k, null); } return false; }
        N t = root, p = null; int c = 0;
        while (t != null) { p = t; c = cmp(k, t.k); if (c == 0) return true; t = c < 0 ? t.l : t.r; }
        if (!put) return false;
        N z = new N(k, p); if (c < 0) p.l = z; else p.r = z; z.red = true;
        while (z != root && z.p.red) {
            N g = z.p.p; boolean left = z.p == g.l; N u = left ? g.r : g.l;
            if (u != null && u.red) { z.p.red = u.red = false; g.red = true; z = g; }
            else {
                if (z == (left ? z.p.r : z.p.l)) { z = z.p; rotate(z, left); }
                z.p.red = false; g.red = true; rotate(g, !left);
            }
        }
        root.red = false; return false;
    }

    public static void main(String[] args) {
        Random r = new Random(5); int n = 0, bad = 0; String first = "";
        for (int t = 0; t < 3000; t++) {
            root = null; var m = new TreeMap<Integer, Integer>(MapOrderProbe::cmp); int range = 1 + r.nextInt(500);
            for (int i = 0; i < 200; i++) {
                int k = r.nextInt(4) == 0 ? i : r.nextInt(range); boolean put = r.nextBoolean();
                log = new ArrayList<>(); if (put) m.put(k, k); else m.get(k); var real = log;
                log = new ArrayList<>(); find(k, put); n++;
                if (!real.equals(log) && bad++ == 0) first = " first: history " + t + " op " + i + " java " + real + " model " + log;
            }
        }
        System.out.println("TreeMap comparator calls: cases=" + n + " mismatches=" + bad + first);

        // LinkedHashMap(access order): a list where get, put, putIfAbsent, getOrDefault move a present key to the end.
        n = 0; bad = 0; first = ""; String[] ops = {"put", "get", "getOrDefault", "putIfAbsent", "containsKey", "remove", "merge", "computeIfAbsent", "compute", "replace"};
        for (int t = 0; t < 5000; t++) {
            var m = new LinkedHashMap<Integer, Integer>(16, 0.75f, true); var model = new ArrayList<Integer>();
            for (int i = 0; i < 60; i++) {
                int k = r.nextInt(12), op = r.nextInt(ops.length); boolean has = model.contains(k);
                switch (op) {
                    case 0 -> m.put(k, i); case 1 -> m.get(k); case 2 -> m.getOrDefault(k, 0); case 3 -> m.putIfAbsent(k, i);
                    case 4 -> m.containsKey(k); case 5 -> m.remove(k); case 6 -> m.merge(k, 1, Integer::sum);
                    case 7 -> m.computeIfAbsent(k, x -> 1); case 8 -> m.compute(k, (x, v) -> 1); default -> m.replace(k, i);
                }
                if (op == 5) model.remove(Integer.valueOf(k));
                else if (op != 4 && (has || op == 0 || op == 3 || op == 6 || op == 7 || op == 8)) { model.remove(Integer.valueOf(k)); model.add(k); }
                n++;
                if (!new ArrayList<>(m.keySet()).equals(model)) { if (bad++ == 0) first = " first: " + ops[op] + "(" + k + ") java " + m.keySet() + " model " + model; break; }
            }
        }
        System.out.println("LinkedHashMap access order: cases=" + n + " mismatches=" + bad + first);

        n = 0; bad = 0;
        for (int t = 0; t < 3000; t++) {
            var d = new ArrayDeque<Integer>(); var model = new ArrayList<Integer>();
            for (int i = 0; i < 80; i++) {
                switch (r.nextInt(4)) {
                    case 0 -> { d.addFirst(i); model.add(0, i); } case 1 -> { d.addLast(i); model.add(i); }
                    case 2 -> { d.pollFirst(); if (!model.isEmpty()) model.remove(0); } default -> { d.pollLast(); if (!model.isEmpty()) model.remove(model.size() - 1); }
                }
                n++; if (!d.toString().equals(model.toString())) bad++;
            }
        }
        System.out.println("ArrayDeque.toString == front-to-back list: cases=" + n + " mismatches=" + bad);
        var pq = new PriorityQueue<Integer>(Comparator.reverseOrder()); for (int x : new int[] {3, 1, 4, 1, 5, 9, 2, 6}) pq.add(x);
        System.out.println("reverse PriorityQueue prints " + pq);
    }
}
