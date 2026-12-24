// Uses: LinkedHashMap, Optional, Objects, streams
import java.util.*;
import java.util.stream.*;
public class ShoppingCart {
    record Item(String name, double price) {}
    static Optional<Item> find(List<Item> items, String n) {
        return items.stream().filter(i -> Objects.equals(i.name(), n)).findFirst();
    }
    public static void main(String[] args) {
        List<Item> items = List.of(new Item("milk", 1.25), new Item("bread", 2.5), new Item("dates", 6.75));
        Map<String, Integer> cart = new LinkedHashMap<>();
        for (String n : "dates milk milk soap bread milk".split(" ")) cart.merge(n, 1, Integer::sum);
        double total = 0;
        for (var e : cart.entrySet()) {
            Optional<Item> it = find(items, e.getKey());
            if (it.isPresent()) {
                double line = it.get().price() * e.getValue();
                total += line;
                System.out.printf("%s x%d = %.2f%n", e.getKey(), e.getValue(), line);
            } else {
                System.out.println("unknown " + e.getKey());
            }
        }
        System.out.println("total " + total);
        System.out.println(find(items, "milk").map(Item::price).orElse(0.0));
        System.out.println(find(items, "x"));
        System.out.println(items.stream().mapToDouble(Item::price).sum());
    }
}
