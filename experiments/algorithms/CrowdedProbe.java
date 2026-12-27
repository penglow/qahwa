import java.util.*;

/** A model of HashMap's order, also with many equal hashes: every way to add and remove, crowded buckets included. */
public class CrowdedProbe {
    record Key(int id, int h) implements Comparable<Key> {
        @Override public int hashCode() { return h; }
        public int compareTo(Key o) { return h != o.h ? Integer.compare(h, o.h) : Integer.compare(id, o.id); }
        public String toString() { return id + ":" + h; }
    }
    static final class Node { Key k; Node l, r, p; boolean red; Node(Key k) { this.k = k; } }
    static final class Bin {
        Node root; List<Key> list = new ArrayList<>();
        void rotate(Node x, boolean left) {
            Node y = left ? x.r : x.l, mid = left ? y.l : y.r;
            if (left) { x.r = mid; y.l = x; } else { x.l = mid; y.r = x; }
            if (mid != null) mid.p = x;
            y.p = x.p; if (x.p == null) root = y; else if (x.p.l == x) x.p.l = y; else x.p.r = y; x.p = y;
        }
        void front() { list.remove(root.k); list.add(0, root.k); }
        void treeify() { root = null; for (Key k : list) link(k); front(); }
        Node link(Key k) {
            Node p = null; for (Node c = root; c != null; c = k.compareTo(c.k) < 0 ? c.l : c.r) p = c;
            Node parent = p, z = new Node(k); z.p = p; z.red = true;
            if (p == null) root = z; else if (k.compareTo(p.k) < 0) p.l = z; else p.r = z;
            while (z != root && z.p.red) {
                Node g = z.p.p; boolean left = g.l == z.p; Node u = left ? g.r : g.l;
                if (red(u)) { z.p.red = u.red = false; g.red = true; z = g; continue; }
                if (z == (left ? z.p.r : z.p.l)) { z = z.p; rotate(z, left); }
                z.p.red = false; g.red = true; rotate(g, !left);
            }
            root.red = false; return parent;
        }
        void addTree(Key k) { Node parent = link(k); list.add(list.indexOf(parent.k) + 1, k); front(); }
        static boolean red(Node n) { return n != null && n.red; }
        void transplant(Node u, Node v) { if (u.p == null) root = v; else if (u == u.p.l) u.p.l = v; else u.p.r = v; if (v != null) v.p = u.p; }
        void remove(Key k, boolean byIterator) {
            list.remove(k);
            if (root == null) return;
            if (list.isEmpty()) { root = null; return; }
            // The size is judged by the shape of the tree, before the key leaves it.
            if (!byIterator && (root.r == null || root.l == null || root.l.l == null)) { root = null; return; }
            Node z = root; while (!z.k.equals(k)) z = k.compareTo(z.k) < 0 ? z.l : z.r;
            Node x, xp; boolean wasRed = z.red;
            if (z.l == null) { x = z.r; xp = z.p; transplant(z, z.r); }
            else if (z.r == null) { x = z.l; xp = z.p; transplant(z, z.l); }
            else {
                Node y = z.r; while (y.l != null) y = y.l;
                wasRed = y.red; x = y.r;
                if (y.p == z) xp = y; else { xp = y.p; transplant(y, y.r); y.r = z.r; y.r.p = y; }
                transplant(z, y); y.l = z.l; y.l.p = y; y.red = z.red;
            }
            if (!wasRed) {
                while (x != root && !red(x)) {
                    boolean left = x == xp.l; Node w = left ? xp.r : xp.l;
                    if (red(w)) { w.red = false; xp.red = true; rotate(xp, left); w = left ? xp.r : xp.l; }
                    if (!red(w.l) && !red(w.r)) { w.red = true; x = xp; xp = x.p; continue; }
                    if (!red(left ? w.r : w.l)) { (left ? w.l : w.r).red = false; w.red = true; rotate(w, !left); w = left ? xp.r : xp.l; }
                    w.red = xp.red; xp.red = false; (left ? w.r : w.l).red = false; rotate(xp, left); x = root;
                }
                if (x != null) x.red = false;
            }
            if (!byIterator) front();
        }
    }
    Bin[] table; int size, threshold;
    CrowdedProbe(int buckets) { threshold = buckets; }
    Bin bin(Key k) { return table[(k.h ^ (k.h >>> 16)) & (table.length - 1)]; }
    void resize() {
        Bin[] old = table; int n = old == null ? threshold : old.length * 2;
        table = new Bin[n]; threshold = n / 4 * 3; for (int i = 0; i < n; i++) table[i] = new Bin();
        if (n < 4) threshold = (int) (n * 0.75f);
        if (old == null) return;
        for (int i = 0; i < old.length; i++) {
            Bin b = old[i], lo = table[i], hi = table[i + old.length];
            for (Key k : b.list) bin(k).list.add(k);
            if (b.root != null) for (Bin s : new Bin[] {lo, hi}) if (s.list.size() > 6) { if (s.list.size() == b.list.size()) s.root = b.root; else s.treeify(); }
        }
    }
    void crowd(Bin b) { if (table.length < 64) resize(); else b.treeify(); }
    void put(Key k) {
        if (table == null) resize();
        Bin b = bin(k); if (b.list.contains(k)) return;
        if (b.root != null) b.addTree(k); else { b.list.add(k); if (b.list.size() >= 9) crowd(b); }
        if (++size > threshold) resize();
    }
    /** compute, computeIfAbsent and merge. */
    void compute(Key k) {
        if (size > threshold || table == null) resize();
        Bin b = bin(k); if (b.list.contains(k)) return;
        if (b.root != null) b.addTree(k); else { b.list.add(0, k); if (b.list.size() >= 8) crowd(b); }
        ++size;
    }
    boolean remove(Key k, boolean byIterator) { if (table == null) return false; Bin b = bin(k); if (!b.list.contains(k)) return false; b.remove(k, byIterator); size--; return true; }
    List<Key> order() { var l = new ArrayList<Key>(); if (table != null) for (Bin b : table) l.addAll(b.list); return l; }

    public static void main(String[] args) {
        long bad = 0, ops = 0; var firsts = new TreeMap<String, String>(); var counts = new TreeMap<String, Integer>();
        Random r = new Random(args.length > 0 ? Long.parseLong(args[0]) : 1);
        long end = System.currentTimeMillis() + 15000; int histories = 0;
        while (System.currentTimeMillis() < end) {
            histories++;
            int cap = r.nextInt(130), want = 1; while (want < cap) want *= 2;
            var m = new HashMap<Key, Integer>(cap); var c = new CrowdedProbe(want);
            int hashes = 1 + r.nextInt(r.nextInt(12) + 1), step = 16 << r.nextInt(6), n = 1 + r.nextInt(300), ids = 1 + r.nextInt(200);
            int growing = r.nextInt(10); String last = "";
            for (int i = 0; i < n; i++) {
                if (r.nextInt(20) == 0) growing = r.nextInt(10);
                Key k = new Key(r.nextInt(ids), r.nextInt(hashes) * step + (r.nextInt(8) == 0 ? r.nextInt(100) : 0));
                String op;
                if (r.nextInt(10) < growing) switch (r.nextInt(5)) {
                    case 0 -> { op = "computeIfAbsent"; m.computeIfAbsent(k, x -> 1); c.compute(k); }
                    case 1 -> { op = "merge"; m.merge(k, 1, Integer::sum); c.compute(k); }
                    case 2 -> { op = "compute"; m.compute(k, (x, y) -> 1); c.compute(k); }
                    case 3 -> { op = "putIfAbsent"; m.putIfAbsent(k, 1); c.put(k); }
                    default -> { op = "put"; m.put(k, 1); c.put(k); }
                } else if (m.isEmpty()) continue;
                else {
                    var all = new ArrayList<>(m.keySet()); k = all.get(r.nextInt(all.size()));
                    switch (r.nextInt(5)) {
                        case 0 -> { op = "iterator"; for (var it = m.keySet().iterator(); it.hasNext(); ) if (it.next().equals(k)) it.remove(); c.remove(k, true); }
                        case 1 -> { op = "compute null"; m.compute(k, (x, y) -> null); c.computeNull(k); }
                        case 2 -> { op = "merge null"; m.merge(k, 1, (x, y) -> null); c.computeNull(k); }
                        case 3 -> { op = "computeIfPresent"; m.computeIfPresent(k, (x, y) -> null); c.remove(k, false); }
                        default -> { op = "remove"; m.remove(k); c.remove(k, false); }
                    }
                }
                ops++;
                if (!c.order().equals(new ArrayList<>(m.keySet()))) {
                    bad++; counts.merge(last + " then " + op, 1, Integer::sum);
                    firsts.putIfAbsent(op, "op " + i + " key " + k + " table " + c.table.length + "\n java  " + m.keySet() + "\n model " + c.order()); break;
                }
                last = op;
            }
        }
        System.out.println(histories + " histories, " + ops + " operations, " + bad + " different");
        counts.forEach((k, v) -> System.out.println("  " + k + ": " + v));
        firsts.forEach((k, v) -> System.out.println(k + " " + (v.length() > 900 ? v.substring(0, 900) : v)));
    }
    void computeNull(Key k) { if (size > threshold) resize(); remove(k, false); }
}
