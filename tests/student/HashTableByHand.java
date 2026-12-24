// Uses: hand-written hash map, arrays, chaining
public class HashTableByHand {
    static class Table {
        static class Entry {
            String key; int val; Entry next;
            Entry(String k, int v, Entry n) { key = k; val = v; next = n; }
        }
        Entry[] buckets = new Entry[8];
        int size;
        int index(String k) { return Math.floorMod(k.hashCode(), buckets.length); }
        void put(String k, int v) {
            for (Entry e = buckets[index(k)]; e != null; e = e.next)
                if (e.key.equals(k)) { e.val = v; return; }
            buckets[index(k)] = new Entry(k, v, buckets[index(k)]);
            size++;
        }
        Integer get(String k) {
            for (Entry e = buckets[index(k)]; e != null; e = e.next)
                if (e.key.equals(k)) return e.val;
            return null;
        }
    }
    public static void main(String[] args) {
        Table t = new Table();
        String[] ws = "one two three four five six seven eight nine ten one two".split(" ");
        for (int i = 0; i < ws.length; i++) t.put(ws[i], i);
        System.out.println(t.size);
        for (String w : new String[]{"one", "two", "ten", "zero"}) System.out.println(w + " " + t.get(w));
        for (String w : ws) System.out.print(t.index(w));
        System.out.println();
        System.out.println("hello".hashCode() + " " + "polygenelubricants".hashCode());
    }
}
