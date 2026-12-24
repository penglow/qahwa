import java.util.*;

/** Two models for crowded buckets: the early table doubling, and iteration order of a tree bucket. */
public class TreeProbe {
    record Key(int id, int h) implements Comparable<Key> {
        @Override public int hashCode() { return h; }
        public int compareTo(Key o) { return h != o.h ? Integer.compare(h, o.h) : Integer.compare(id, o.id); }
    }

    // Model 1: append to the bucket; a 9th key in a bucket doubles a table smaller than 64; also double above 3n/4.
    static List<List<Key>> table = new ArrayList<>();
    static void resize(int n) {
        var old = table; table = new ArrayList<>();
        for (int i = 0; i < n; i++) table.add(new ArrayList<>());
        for (var c : old) for (Key k : c) bucket(k).add(k);
    }
    static List<Key> bucket(Key k) { return table.get((k.h ^ (k.h >>> 16)) & (table.size() - 1)); }

    // Model 2: all keys share one bucket of a large table that does not resize. The tree orders by hash, then compareTo.
    // The bucket is a list plus a red-black
    // tree ordered by compareTo; a later key is listed right after its tree parent; the root is listed first.
    static final class Node { Key k; Node l, r, p; boolean red; Node(Key k) { this.k = k; } }
    static Node root;
    static void rotate(Node x, boolean left) {
        Node y = left ? x.r : x.l, mid = left ? y.l : y.r;
        if (left) x.r = mid; else x.l = mid;
        if (mid != null) mid.p = x;
        y.p = x.p;
        if (x.p == null) root = y; else if (x.p.l == x) x.p.l = y; else x.p.r = y;
        if (left) y.l = x; else y.r = x;
        x.p = y;
    }
    static Node insert(Node z) {
        Node p = null;
        for (Node c = root; c != null; c = z.k.compareTo(c.k) < 0 ? c.l : c.r) p = c;
        z.p = p; Node parent = p;
        if (p == null) root = z; else if (z.k.compareTo(p.k) < 0) p.l = z; else p.r = z;
        z.red = true;
        while (z.p != null && z.p.red) {
            Node g = z.p.p; boolean leftSide = g.l == z.p; Node uncle = leftSide ? g.r : g.l;
            if (uncle != null && uncle.red) { z.p.red = false; uncle.red = false; g.red = true; z = g; continue; }
            if (z == (leftSide ? z.p.r : z.p.l)) { z = z.p; rotate(z, leftSide); }
            z.p.red = false; g.red = true; rotate(g, !leftSide);
        }
        root.red = false;
        return parent;
    }

    public static void main(String[] args) {
        Random r = new Random(5);
        int bad = 0, total = 0;
        for (int round = 0; round < 4000; round++) {
            var m = new HashMap<Key, Integer>(); table = new ArrayList<>(); resize(16);
            int n = r.nextInt(120), size = 0; boolean crowdedLarge = false;
            int spread = 1 + r.nextInt(20), step = 16 << r.nextInt(3);
            for (int i = 0; i < n; i++) {
                Key k = new Key(i, r.nextInt(spread) * step);
                m.put(k, i); bucket(k).add(k); size++;
                if (bucket(k).size() >= 9) { if (table.size() < 64) resize(table.size() * 2); else crowdedLarge = true; }
                if (size > table.size() / 4 * 3) resize(table.size() * 2);
                if (crowdedLarge) break;
            }
            if (crowdedLarge) continue;
            total++;
            var want = new ArrayList<Key>(); for (var c : table) want.addAll(c);
            if (!want.equals(new ArrayList<>(m.keySet()))) bad++;
        }
        System.out.println("early doubling model: " + total + " colliding maps, " + bad + " order mismatches");

        for (boolean mixed : new boolean[] {false, true}) {
        bad = 0;
        for (int round = 0; round < 3000; round++) {
            var m = new HashMap<Object, Integer>(100);
            List<Integer> ids = new ArrayList<>(); for (int i = 0; i < 9 + r.nextInt(60); i++) ids.add(i);
            if (round > 0) Collections.shuffle(ids, r);
            List<Key> list = new ArrayList<>(); root = null;
            for (int id : ids) {
                Key k = new Key(id, mixed ? 7 + 128 * r.nextInt(5) : 7); m.put(k, id);
                if (list.size() < 8) { list.add(k); continue; }
                if (list.size() == 8) { list.add(k); for (Key x : list) insert(new Node(x)); }
                else { Node parent = insert(new Node(k)); list.add(list.indexOf(parent.k) + 1, k); }
                list.remove(root.k); list.add(0, root.k);
            }
            if (!list.equals(new ArrayList<>(m.keySet()))) bad++;
        }
        System.out.println("tree bucket model, inserts only, " + (mixed ? "five hashes" : "one hash") + ": 3000 bucket histories, " + bad + " order mismatches");
        }
    }
}
