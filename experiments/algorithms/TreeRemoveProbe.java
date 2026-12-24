import java.util.*;

/** Tree buckets: removal, and splitting when the table doubles. Buckets are kept large, so none turns back into a list. */
public class TreeRemoveProbe {
    record Key(int id, int h) implements Comparable<Key> {
        @Override public int hashCode() { return h; }
        public int compareTo(Key o) { return h != o.h ? Integer.compare(h, o.h) : Integer.compare(id, o.id); }
    }
    static final class Node { Key k; Node l, r, p; boolean red; Node(Key k) { this.k = k; } }
    static final class Bin {
        Node root; final List<Key> list = new ArrayList<>();
        void rotate(Node x, boolean left) {
            Node y = left ? x.r : x.l, mid = left ? y.l : y.r;
            if (left) { x.r = mid; y.l = x; } else { x.l = mid; y.r = x; }
            if (mid != null) mid.p = x;
            y.p = x.p; if (x.p == null) root = y; else if (x.p.l == x) x.p.l = y; else x.p.r = y; x.p = y;
        }
        void front() { list.remove(root.k); list.add(0, root.k); }
        void add(Key k) {
            Node p = null; for (Node c = root; c != null; c = k.compareTo(c.k) < 0 ? c.l : c.r) p = c;
            Node z = new Node(k); z.p = p; z.red = true;
            if (p == null) root = z; else if (k.compareTo(p.k) < 0) p.l = z; else p.r = z;
            list.add(p == null ? 0 : list.indexOf(p.k) + 1, k);
            while (z != root && z.p.red) {
                Node g = z.p.p; boolean left = g.l == z.p; Node u = left ? g.r : g.l;
                if (red(u)) { z.p.red = u.red = false; g.red = true; z = g; continue; }
                if (z == (left ? z.p.r : z.p.l)) { z = z.p; rotate(z, left); }
                z.p.red = false; g.red = true; rotate(g, !left);
            }
            root.red = false; front();
        }
        static boolean red(Node n) { return n != null && n.red; }
        void transplant(Node u, Node v) { if (u.p == null) root = v; else if (u == u.p.l) u.p.l = v; else u.p.r = v; if (v != null) v.p = u.p; }
        // CLRS deletion: a node with two children is replaced by its successor.
        void remove(Key k) {
            Node z = root; while (!z.k.equals(k)) z = k.compareTo(z.k) < 0 ? z.l : z.r;
            list.remove(k);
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
            if (root != null) front();
        }
    }
    static Bin build(List<Key> keys) { var b = new Bin(); for (Key k : keys) b.add(k); return b; }

    public static void main(String[] args) {
        Random r = new Random(9);
        // Removal: one tree bucket in a 256-bucket table that does not grow.
        int ops = 0, bad = 0, histories = 3000; String first = "";
        for (int t = 0; t < histories; t++) {
            var m = new HashMap<Key, Integer>(200); var bin = new Bin(); int id = 0, hashes = 1 + r.nextInt(5);
            var start = new ArrayList<Key>();
            for (int i = 0; i < 9; i++) { Key k = new Key(r.nextInt(1_000_000), 7 + 256 * r.nextInt(hashes)); start.add(k); m.put(k, 0); }
            // A new tree keeps the list order and moves the root to the front.
            for (Key k : start) bin.add(k);
            bin.list.clear(); bin.list.addAll(start); bin.front();
            for (int i = 0; i < 80; i++) {
                if (bin.list.size() > 14 && (r.nextBoolean() || bin.list.size() > 60)) { Key k = bin.list.get(r.nextInt(bin.list.size())); m.remove(k); bin.remove(k); }
                else { Key k = new Key(1_000_000 + id++, 7 + 256 * r.nextInt(hashes)); m.put(k, 0); bin.add(k); }
                ops++;
                if (!bin.list.equals(new ArrayList<>(m.keySet()))) { if (bad++ == 0) first = " first: history " + t + " op " + i + " size " + bin.list.size() + " java " + new ArrayList<>(m.keySet()).subList(0, 3) + " model " + bin.list.subList(0, 3); break; }
            }
        }
        System.out.println("tree bucket with removals: histories=" + histories + " ops=" + ops + " mismatching histories=" + bad + first);

        // How small must a bucket get before the model above (which never turns a tree back into a list) stops matching?
        int largest = 0, smallest = 99, diverged = 0;
        for (int t = 0; t < 3000; t++) {
            var m = new HashMap<Key, Integer>(200); var bin = new Bin(); var start = new ArrayList<Key>();
            for (int i = 0; i < 30; i++) { Key k = new Key(r.nextInt(1000) * 1000 + i, 7); start.add(k); m.put(k, 0); }
            for (Key k : start.subList(0, 9)) bin.add(k);
            bin.list.clear(); bin.list.addAll(start.subList(0, 9)); bin.front();
            for (Key k : start.subList(9, 30)) bin.add(k);
            for (int i = 0; i < 200; i++) {
                if (bin.list.size() > 1 && (r.nextInt(3) > 0 || bin.list.size() >= 8)) { Key k = bin.list.get(r.nextInt(bin.list.size())); m.remove(k); bin.remove(k); }
                else { Key k = new Key(2_000_000 + i, 7); m.put(k, 0); bin.add(k); }
                if (!bin.list.equals(new ArrayList<>(m.keySet()))) { diverged++; largest = Math.max(largest, bin.list.size()); smallest = Math.min(smallest, bin.list.size()); break; }
            }
        }
        System.out.println("shrinking tree buckets, model without reversion: diverged in " + diverged + " of 3000, at bucket sizes " + smallest + " to " + largest);

        // Growth: 128 buckets, hashes 7 and 135 share a bucket until the table has 256.
        bad = 0; first = ""; int cases = 3000;
        for (int t = 0; t < cases; t++) {
            var m = new HashMap<Key, Integer>(100); var bin = new Bin();
            int n = 24 + r.nextInt(40); var start = new ArrayList<Key>(); int share = 1 + r.nextInt(9);
            for (int i = 0; i < n; i++) { Key k = new Key(1000 * r.nextInt(1000) + i, 7 + 128 * (r.nextInt(10) < share ? 1 : 0)); start.add(k); m.put(k, 0); }   // ids are distinct
            for (Key k : start.subList(0, 9)) bin.add(k);
            bin.list.clear(); bin.list.addAll(start.subList(0, 9)); bin.front();
            for (Key k : start.subList(9, n)) bin.add(k);
            for (int i = 0; m.size() <= 96; i++) m.put(new Key(2_000_000 + i, 8 + i), 0);
            var lo = new ArrayList<Key>(); var hi = new ArrayList<Key>(); for (Key k : bin.list) (k.h == 7 ? lo : hi).add(k);
            // Each side keeps list order; a side that lost keys builds a new tree and lists its root first. Sides of 6 or fewer become plain lists.
            for (var side : List.of(lo, hi)) if (side.size() > 6 && side.size() < n) { var root = build(side).root.k; side.remove(root); side.add(0, root); }
            var gotLo = new ArrayList<Key>(); var gotHi = new ArrayList<Key>();
            for (Key k : m.keySet()) if (k.id < 2_000_000) (k.h == 7 ? gotLo : gotHi).add(k);
            if (!gotLo.equals(lo) || !gotHi.equals(hi)) { if (bad++ == 0) first = " first: case " + t + " sides " + lo.size() + "/" + hi.size() + " java " + gotLo + " model " + lo; }
        }
        System.out.println("tree bucket split on growth: cases=" + cases + " mismatches=" + bad + (first.length() > 300 ? first.substring(0, 300) : first));
    }
}
