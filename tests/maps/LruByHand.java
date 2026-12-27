import java.util.HashMap;
import java.util.Map;

/** A least-recently-used cache built from a map and a doubly linked list. */
class LruByHand {
    static class Node {
        final String key;
        int value;
        Node prev;
        Node next;
        Node(String key, int value) { this.key = key; this.value = value; }
    }

    final int capacity;
    final Map<String, Node> map = new HashMap<>();
    Node head;
    Node tail;

    LruByHand(int capacity) { this.capacity = capacity; }

    void moveToFront(Node n) {
        if (n == head) return;
        if (n.prev != null) n.prev.next = n.next;
        if (n.next != null) n.next.prev = n.prev;
        if (n == tail) tail = n.prev;
        n.prev = null;
        n.next = head;
        if (head != null) head.prev = n;
        head = n;
        if (tail == null) tail = n;
    }

    void addToFront(Node n) {
        n.prev = null;
        n.next = head;
        if (head != null) head.prev = n;
        head = n;
        if (tail == null) tail = n;
    }

    void remove(Node n) {
        if (n.prev != null) n.prev.next = n.next;
        else head = n.next;
        if (n.next != null) n.next.prev = n.prev;
        else tail = n.prev;
        n.prev = null;
        n.next = null;
    }

    Integer get(String key) {
        Node n = map.get(key);
        if (n == null) return null;
        moveToFront(n);
        return n.value;
    }

    void put(String key, int value) {
        if (capacity == 0) return;
        Node n = map.get(key);
        if (n != null) {
            n.value = value;
            moveToFront(n);
            return;
        }
        if (map.size() == capacity) {
            Node old = tail;
            remove(old);
            map.remove(old.key);
        }
        n = new Node(key, value);
        addToFront(n);
        map.put(key, n);
    }

    boolean removeKey(String key) {
        Node n = map.get(key);
        if (n == null) return false;
        remove(n);
        map.remove(key);
        return true;
    }

    String order() {
        StringBuilder sb = new StringBuilder();
        for (Node n = head; n != null; n = n.next) {
            if (sb.length() > 0) sb.append(' ');
            sb.append(n.key).append('=').append(n.value);
        }
        return sb.toString();
    }

    public static void main(String[] args) {
        LruByHand cache = new LruByHand(3);
        cache.put("a", 1);
        cache.put("b", 2);
        cache.put("c", 3);
        System.out.println(cache.order() + " | " + cache.map.keySet());
        System.out.println("get a " + cache.get("a") + " " + cache.order());
        System.out.println("get z " + cache.get("z") + " " + cache.order());
        cache.put("d", 4);
        System.out.println("put d " + cache.order() + " | " + cache.map.keySet() + " " + cache.map.size());
        cache.put("b", 20);
        System.out.println("put b again " + cache.order());
        System.out.println("get c " + cache.get("c") + " " + cache.order());
        cache.put("e", 5);
        System.out.println("put e " + cache.order() + " " + cache.get("a") + " " + cache.get("d") + " " + cache.order());
        System.out.println("remove b " + cache.removeKey("b") + " " + cache.removeKey("zz") + " " + cache.order() + " " + cache.map.size());
        cache.put("f", 6);
        cache.put("g", 7);
        System.out.println("more " + cache.order() + " " + cache.map.keySet());
        LruByHand zero = new LruByHand(0);
        zero.put("x", 1);
        System.out.println("zero " + zero.order() + " " + zero.get("x") + " " + zero.map.size());
        LruByHand one = new LruByHand(1);
        one.put("x", 1);
        one.put("y", 2);
        System.out.println("one " + one.order() + " " + one.map.keySet());
    }
}
