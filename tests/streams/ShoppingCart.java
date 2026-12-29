import java.util.*;
import java.util.stream.*;

/** A small shopping cart with double totals, averages and statistics. */
class ShoppingCart {
    static class Item {
        private final String name;
        private final double price;
        private final int quantity;

        Item(String name, double price, int quantity) {
            this.name = name;
            this.price = price;
            this.quantity = quantity;
        }

        String getName() { return name; }
        double getPrice() { return price; }
        int getQuantity() { return quantity; }
        double lineTotal() { return price * quantity; }
    }

    public static void main(String[] args) {
        List<Item> cart = List.of(
                new Item("tea", 2.5, 2),
                new Item("coffee", 1.5, 3),
                new Item("cake", 4.0, 1),
                new Item("cups", 3.0, 2));
        double total = cart.stream().mapToDouble(Item::lineTotal).sum();
        double collected = cart.stream().collect(Collectors.summingDouble(Item::lineTotal));
        System.out.println("total " + total + " collected " + collected);
        System.out.println("items " + cart.stream().map(i -> i.getName() + " x" + i.getQuantity()).collect(Collectors.joining(", ")));
        System.out.println("count " + cart.stream().count() + " quantity " + cart.stream().mapToInt(Item::getQuantity).sum());
        System.out.println("prices " + cart.stream().map(Item::getPrice).sorted().collect(Collectors.toList()));
        System.out.println("average price " + cart.stream().mapToDouble(Item::getPrice).average());
        DoubleSummaryStatistics prices = cart.stream().collect(Collectors.summarizingDouble(Item::getPrice));
        System.out.println("price stats " + prices);
        List<String> overTwo = cart.stream().filter(i -> i.getPrice() > 2.0).map(Item::getName).sorted().collect(Collectors.toList());
        System.out.println("over two " + overTwo);
        Optional<Item> mostExpensive = cart.stream().max(Comparator.comparingDouble(Item::getPrice).thenComparing(Item::getName));
        System.out.println("most expensive " + mostExpensive.map(Item::getName).orElse("none"));
        List<String> cheapestFirst = cart.stream()
                .sorted(Comparator.comparingDouble(Item::getPrice).thenComparing(Item::getName))
                .map(Item::getName)
                .collect(Collectors.toList());
        System.out.println("cheapest first " + cheapestFirst);
        List<String> byLine = cart.stream()
                .sorted(Comparator.comparingDouble(Item::lineTotal).reversed().thenComparing(Item::getName))
                .map(i -> i.getName() + "=" + i.lineTotal())
                .collect(Collectors.toList());
        System.out.println("by line total " + byLine);
        System.out.println("discounted " + cart.stream().mapToDouble(i -> i.lineTotal() * 0.9).sum());
        Map<Boolean, List<String>> cheap = cart.stream().collect(
                Collectors.partitioningBy(i -> i.getPrice() < 3.0, Collectors.mapping(Item::getName, Collectors.toList())));
        System.out.println("cheap " + cheap.get(true) + " pricey " + cheap.get(false));
        Map<String, Integer> quantities = cart.stream().collect(
                Collectors.toMap(Item::getName, Item::getQuantity, Integer::sum, TreeMap::new));
        System.out.println("quantities " + quantities);

        List<Item> empty = List.of();
        System.out.println("empty total " + empty.stream().mapToDouble(Item::lineTotal).sum()
                + " average " + empty.stream().mapToDouble(Item::getPrice).average()
                + " best " + empty.stream().max(Comparator.comparingDouble(Item::getPrice)));
        System.out.println("empty stats " + empty.stream().collect(Collectors.summarizingDouble(Item::getPrice)));
    }
}
