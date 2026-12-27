import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** A small inventory that keeps its counts in a map and throws its own exceptions. */
class Inventory {
    static class UnknownItemException extends Exception {
        UnknownItemException(String name) { super("unknown item: " + name); }
    }

    static class OutOfStockException extends Exception {
        final String item;
        final int wanted;
        final int have;
        OutOfStockException(String item, int wanted, int have) {
            super(item + ": wanted " + wanted + ", have " + have);
            this.item = item;
            this.wanted = wanted;
            this.have = have;
        }
        int missing() { return wanted - have; }
    }

    static class BadQuantityException extends RuntimeException {
        BadQuantityException(int qty) { super("quantity must be positive: " + qty); }
    }

    final Map<String, Integer> stock = new HashMap<>();
    final int capacity;

    Inventory(int capacity) {
        if (capacity < 0) throw new IllegalArgumentException("capacity negative: " + capacity);
        this.capacity = capacity;
    }

    void add(String item, int qty) {
        Objects.requireNonNull(item, "item");
        if (qty <= 0) throw new BadQuantityException(qty);
        int old = stock.getOrDefault(item, 0);
        int now = old + qty;
        if (now > capacity) throw new IllegalStateException("too many " + item + ": " + now);
        stock.put(item, now);
    }

    int remove(String item, int qty) throws UnknownItemException, OutOfStockException {
        Objects.requireNonNull(item, "item");
        if (qty <= 0) throw new BadQuantityException(qty);
        Integer have = stock.get(item);
        if (have == null) throw new UnknownItemException(item);
        if (have < qty) throw new OutOfStockException(item, qty, have);
        int left = have - qty;
        if (left == 0) stock.remove(item);
        else stock.put(item, left);
        return left;
    }

    int count(String item) { return stock.getOrDefault(item, 0); }
    boolean has(String item) { return stock.containsKey(item); }
    int kinds() { return stock.size(); }
    int total() {
        int sum = 0;
        for (int v : stock.values()) sum += v;
        return sum;
    }
    List<String> names() {
        List<String> ns = new ArrayList<>(stock.keySet());
        Collections.sort(ns);
        return ns;
    }

    public static void main(String[] args) throws Exception {
        Inventory inv = new Inventory(10);
        inv.add("apple", 3);
        inv.add("pear", 2);
        inv.add("apple", 2);
        System.out.println(inv.count("apple") + " " + inv.count("pear") + " " + inv.count("plum") + " " + inv.has("plum") + " " + inv.kinds() + " " + inv.total());
        System.out.println(inv.names() + " " + inv.stock);
        System.out.println("left " + inv.remove("apple", 5) + " " + inv.has("apple") + " " + inv.kinds() + " " + inv.total());
        try {
            inv.remove("plum", 1);
        } catch (UnknownItemException ex) {
            System.out.println(ex.getClass().getSimpleName() + " " + ex.getMessage() + " " + ex.getCause());
        }
        try {
            inv.remove("pear", 5);
        } catch (OutOfStockException ex) {
            System.out.println(ex.getClass().getSimpleName() + " " + ex.getMessage() + " " + ex.item + " " + ex.wanted + " " + ex.have + " " + ex.missing());
        }
        System.out.println(inv.count("pear") + " " + inv.kinds());
        try {
            inv.add("pear", 0);
        } catch (BadQuantityException ex) {
            System.out.println(ex.getClass().getSimpleName() + " " + ex.getMessage());
        }
        try {
            inv.add("pear", -2);
        } catch (BadQuantityException ex) {
            System.out.println(ex.getClass().getSimpleName() + " " + ex.getMessage());
        }
        try {
            inv.add("pear", 9);
        } catch (IllegalStateException ex) {
            System.out.println(ex.getClass().getSimpleName() + " " + ex.getMessage());
        }
        try {
            inv.add(null, 1);
        } catch (NullPointerException ex) {
            System.out.println(ex.getClass().getSimpleName() + " " + ex.getMessage());
        }
        try {
            new Inventory(-1);
        } catch (IllegalArgumentException ex) {
            System.out.println(ex.getClass().getSimpleName() + " " + ex.getMessage());
        }
        Inventory small = new Inventory(5);
        small.add("tea", 5);
        System.out.println(small.remove("tea", 5) + " " + small.has("tea") + " " + small.kinds() + " " + small.total() + " " + small.stock);
        try {
            small.remove("tea", 1);
        } catch (UnknownItemException ex) {
            System.out.println("after empty " + ex.getMessage());
        }
        small.stock.put("gift", 1);
        System.out.println(small.total() + " " + small.names());
    }
}
