import java.util.ArrayList;
import java.util.List;

public class BadForgottenReturn {
    enum Category {
        FOOD("food", 5),
        TOOL("tool", 15),
        BOOK("book", 10);

        final String label;
        final int shelfDays;

        Category(String label, int shelfDays) {
            this.label = label;
            this.shelfDays = shelfDays;
        }

        boolean perishable() {
            return shelfDays <= 5;
        }
    }

    record Item(String name, Category category, int quantity, int unitCents) {
        Item {
            if (name == null || name.isBlank()) {
                throw new IllegalArgumentException("item name required");
            }
            if (quantity < 0 || unitCents < 0) {
                throw new IllegalArgumentException("negative quantity or price");
            }
        }

        int lineCents() {
            return quantity * unitCents;
        }

        String render() {
            return String.format("%-10s %-6s %2d x %4d = %5d", name, category.label, quantity, unitCents, lineCents());
        }
    }

    static int stockValue(List<Item> items) {
        int total = 0;
        for (Item item : items) {
            total += item.lineCents();
            if (total > 100000) {
                return total;
            }
        }
    }

    static int countPerishable(List<Item> items) {
        int count = 0;
        for (Item item : items) {
            if (item.category().perishable()) {
                count += item.quantity();
            }
        }
        return count;
    }

    public static void main(String[] args) {
        List<Item> items = new ArrayList<>(List.of(
                new Item("rice", Category.FOOD, 12, 450),
                new Item("drill", Category.TOOL, 3, 5200),
                new Item("atlas", Category.BOOK, 5, 1800),
                new Item("oats", Category.FOOD, 20, 320),
                new Item("plier", Category.TOOL, 2, 3900)));
        try {
            items.add(new Item("bad", Category.BOOK, -1, 100));
        } catch (IllegalArgumentException e) {
            System.out.println("rejected: " + e.getMessage());
        }
        System.out.println("categories: " + List.of(Category.values()));
        for (Item item : items) {
            System.out.println("  " + item.render());
        }
        System.out.println("perishable units: " + countPerishable(items));
        System.out.println("stock value: " + stockValue(items));
        System.out.println("valueOf compare: " + Category.valueOf("TOOL").compareTo(Category.FOOD));
        System.out.println("line total check: " + items.stream().mapToInt(Item::lineCents).sum());
    }
}
