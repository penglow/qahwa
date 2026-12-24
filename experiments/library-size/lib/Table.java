package lib;

import java.util.Iterator;

/** Original implementation: HashMap from its public API documentation and observed order. No tree buckets. */
public class Table<K, V> {
    static final class Node<K, V> {
        final int hash;
        final K key;
        V value;
        Node<K, V> next;

        Node(int hash, K key, V value) {
            this.hash = hash;
            this.key = key;
            this.value = value;
        }
    }

    Node<K, V>[] buckets;
    int size;
    int changes;

    static int spread(Object key) {
        if (key == null) {
            return 0;
        }
        int h = key.hashCode();
        return h ^ (h >>> 16);
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    Node<K, V> find(Object key) {
        if (buckets == null) {
            return null;
        }
        int h = spread(key);
        Node<K, V> n = buckets[h & (buckets.length - 1)];
        while (n != null) {
            if (n.hash == h && (n.key == key || key != null && key.equals(n.key))) {
                return n;
            }
            n = n.next;
        }
        return null;
    }

    public V get(Object key) {
        Node<K, V> n = find(key);
        return n == null ? null : n.value;
    }

    public V getOrDefault(Object key, V other) {
        Node<K, V> n = find(key);
        return n == null ? other : n.value;
    }

    public boolean containsKey(Object key) {
        return find(key) != null;
    }

    @SuppressWarnings("unchecked")
    void resize() {
        if (buckets == null) {
            buckets = new Node[16];
            return;
        }
        Node<K, V>[] old = buckets;
        int n = old.length;
        Node<K, V>[] bigger = new Node[n * 2];
        for (int i = 0; i < n; i++) {
            Node<K, V> lowTail = null;
            Node<K, V> highTail = null;
            Node<K, V> e = old[i];
            while (e != null) {
                Node<K, V> next = e.next;
                e.next = null;
                if ((e.hash & n) == 0) {
                    if (lowTail == null) {
                        bigger[i] = e;
                    } else {
                        lowTail.next = e;
                    }
                    lowTail = e;
                } else {
                    if (highTail == null) {
                        bigger[i + n] = e;
                    } else {
                        highTail.next = e;
                    }
                    highTail = e;
                }
                e = next;
            }
        }
        buckets = bigger;
    }

    public V put(K key, V value) {
        Node<K, V> n = find(key);
        if (n != null) {
            V old = n.value;
            n.value = value;
            return old;
        }
        if (buckets == null) {
            resize();
        }
        int h = spread(key);
        Node<K, V> added = new Node<K, V>(h, key, value);
        int i = h & (buckets.length - 1);
        Node<K, V> tail = buckets[i];
        if (tail == null) {
            buckets[i] = added;
        } else {
            while (tail.next != null) {
                tail = tail.next;
            }
            tail.next = added;
        }
        changes++;
        size++;
        if (size > (buckets.length >> 2) * 3) {
            resize();
        }
        return null;
    }

    public V putIfAbsent(K key, V value) {
        Node<K, V> n = find(key);
        if (n != null && n.value != null) {
            return n.value;
        }
        return put(key, value);
    }

    public V remove(Object key) {
        Node<K, V> n = find(key);
        if (n == null) {
            return null;
        }
        int i = n.hash & (buckets.length - 1);
        Node<K, V> before = buckets[i];
        if (before == n) {
            buckets[i] = n.next;
        } else {
            while (before.next != n) {
                before = before.next;
            }
            before.next = n.next;
        }
        changes++;
        size--;
        return n.value;
    }

    public void clear() {
        changes++;
        size = 0;
        if (buckets != null) {
            for (int i = 0; i < buckets.length; i++) {
                buckets[i] = null;
            }
        }
    }

    public Iterator<K> keys() {
        return new Keys<K, V>(this);
    }

    static final class Keys<K, V> implements Iterator<K> {
        final Table<K, V> map;
        int bucket;
        int expected;
        Node<K, V> next;
        Node<K, V> last;

        Keys(Table<K, V> map) {
            this.map = map;
            expected = map.changes;
            advance();
        }

        void advance() {
            while (next == null && map.buckets != null && bucket < map.buckets.length) {
                next = map.buckets[bucket];
                bucket++;
            }
        }

        public boolean hasNext() {
            return next != null;
        }

        public K next() {
            if (expected != map.changes) {
                throw new java.util.ConcurrentModificationException();
            }
            if (next == null) {
                throw new java.util.NoSuchElementException();
            }
            last = next;
            next = next.next;
            advance();
            return last.key;
        }

        public void remove() {
            if (last == null) {
                throw new IllegalStateException();
            }
            if (expected != map.changes) {
                throw new java.util.ConcurrentModificationException();
            }
            map.remove(last.key);
            last = null;
            expected = map.changes;
        }
    }
}
