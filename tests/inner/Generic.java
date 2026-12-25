/** Inner classes of generic classes: they use the type parameters of the class around them. */
class Generic<T> {
    class Node { T v; Node next; Node(T v, Node next) { this.v = v; this.next = next; } }
    interface Walk<E> { boolean more(); E step(); }
    Node head;
    int size;
    void push(T t) { head = new Node(t, head); size++; }
    Walk<T> walk() {
        return new Walk<T>() {
            Node at = head;
            public boolean more() { return at != null; }
            public T step() { T t = at.v; at = at.next; return t; }
        };
    }
    class Cursor<U> { U extra; Node n = head; T now() { return n.v; } }
    static class Map<K, V> {
        private Entry<K, V>[] all;
        @SuppressWarnings("unchecked") Map() { all = (Entry<K, V>[]) new Entry<?, ?>[4]; }
        static class Entry<K, V> { final K k; V v; Entry<K, V> next; Entry(K k, V v, Entry<K, V> n) { this.k = k; this.v = v; next = n; } }
        void put(K k, V v) {
            int i = k.hashCode() & 3;
            for (Entry<K, V> e = all[i]; e != null; e = e.next) if (e.k.equals(k)) { e.v = v; return; }
            all[i] = new Entry<>(k, v, all[i]);
        }
        V get(K k) { for (Entry<K, V> e = all[k.hashCode() & 3]; e != null; e = e.next) if (e.k.equals(k)) return e.v; return null; }
    }
    public static void main(String[] args) {
        Generic<Integer> g = new Generic<>();
        for (int i = 0; i < 4; i++) g.push(i * i);
        int sum = 0;
        for (Generic.Walk<Integer> w = g.walk(); w.more(); ) sum = sum * 10 + w.step();
        System.out.println(sum + " " + g.head.v + g.head.next.v.hashCode());
        Generic<Integer>.Cursor<String> c = g.new Cursor<String>();
        c.extra = "e";
        int now = c.now();
        System.out.println(now + c.extra.length());
        Generic<Integer>.Node n = g.new Node(5, null);
        System.out.println(n.v + 1);
        Map<String, Integer> m = new Map<>();
        for (String s : "a b c a d e a".split(" ")) { Integer old = m.get(s); m.put(s, old == null ? 1 : old + 1); }
        System.out.println(m.get("a") + m.get("e") + " " + m.get("z"));
    }
}
