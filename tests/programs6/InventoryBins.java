// needs EnumMap, EnumSet and class literals
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class InventoryBins {
    enum Flag {
        FRAGILE("fragile", 25),
        COLD("cold", 40),
        HAZMAT("hazard", 90),
        OVERSIZE("oversize", 60);

        final String label;
        final int cents;

        Flag(String label, int cents) {
            this.label = label;
            this.cents = cents;
        }

        String tag() {
            return label + "(" + cents + "c)";
        }
    }

    record Item(String sku, String name, String bin, int qty, Set<Flag> flags) {
        Item {
            if (sku == null || sku.length() < 3 || !sku.equals(sku.toUpperCase())) {
                throw new IllegalArgumentException("bad sku: " + sku);
            }
            if (bin == null || bin.length() < 2) {
                throw new IllegalArgumentException("bad bin: " + bin);
            }
            if (qty < 0) {
                throw new IllegalArgumentException("negative quantity for " + sku);
            }
            flags = flags.isEmpty() ? EnumSet.noneOf(Flag.class) : EnumSet.copyOf(flags);
        }

        int handlingCents() {
            int sum = 0;
            for (Flag flag : flags) {
                sum += flag.cents;
            }
            return sum * qty;
        }

        Item withQty(int newQty) {
            return new Item(sku, name, bin, newQty, flags);
        }
    }

    sealed interface Change permits Restock, Ship, Relocate {
    }

    record Restock(String sku, int added) implements Change {
        Restock {
            if (added <= 0) {
                throw new IllegalArgumentException("restock must be positive");
            }
        }
    }

    record Ship(String sku, int taken, String destination) implements Change {
        Ship {
            if (taken <= 0) {
                throw new IllegalArgumentException("ship must be positive");
            }
        }
    }

    record Relocate(String sku, String newBin) implements Change {
    }

    static String apply(Change change, Map<String, Item> stock) {
        return switch (change) {
            case Restock(var sku, var added) -> {
                Item item = stock.get(sku);
                if (item == null) {
                    yield "restock failed: no sku " + sku;
                }
                stock.put(sku, item.withQty(item.qty() + added));
                yield "restocked " + sku + " +" + added + " -> " + (item.qty() + added);
            }
            case Ship(var sku, var taken, var destination) -> {
                Item item = stock.get(sku);
                if (item == null) {
                    yield "ship failed: no sku " + sku;
                }
                if (item.qty() < taken) {
                    yield "ship short: " + sku + " wants " + taken + ", has " + item.qty();
                }
                stock.put(sku, item.withQty(item.qty() - taken));
                yield "shipped " + taken + " " + sku + " to " + destination + ", left " + (item.qty() - taken);
            }
            case Relocate(var sku, var newBin) -> {
                Item item = stock.get(sku);
                if (item == null) {
                    yield "relocate failed: no sku " + sku;
                }
                stock.put(sku, new Item(item.sku(), item.name(), newBin, item.qty(), item.flags()));
                yield "moved " + sku + " from " + item.bin() + " to " + newBin;
            }
        };
    }

    public static void main(String[] args) {
        Map<String, Item> stock = new LinkedHashMap<>();
        stock.put("TEA01", new Item("TEA01", "green tea", "A1", 24, EnumSet.of(Flag.COLD)));
        stock.put("MUG02", new Item("MUG02", "ceramic mug", "B2", 40, EnumSet.of(Flag.FRAGILE)));
        stock.put("LMP03", new Item("LMP03", "desk lamp", "B4", 12, EnumSet.of(Flag.FRAGILE, Flag.OVERSIZE)));
        stock.put("CHM04", new Item("CHM04", "cleaning mix", "C1", 8, EnumSet.of(Flag.HAZMAT)));
        stock.put("BOX05", new Item("BOX05", "shipping box", "D3", 65, EnumSet.noneOf(Flag.class)));
        stock.put("ICE06", new Item("ICE06", "cold pack", "A3", 18, EnumSet.of(Flag.COLD, Flag.OVERSIZE)));

        System.out.println("stock classes: " + Item.class.getSimpleName() + ", " + Change.class.getSimpleName()
                + ", flag class " + Flag.class.getSimpleName());

        List<Change> changes = new ArrayList<>(List.of(
                new Restock("TEA01", 12),
                new Ship("MUG02", 8, "north store"),
                new Ship("LMP03", 20, "south store"),
                new Relocate("CHM04", "H1"),
                new Restock("BOX05", 20),
                new Ship("ICE06", 3, "harbor depot"),
                new Ship("NOPE", 1, "anywhere"),
                new Restock("BAD", 5)));
        for (Change change : changes) {
            try {
                System.out.println("  " + apply(change, stock));
            } catch (IllegalArgumentException e) {
                System.out.println("  rejected: " + e.getMessage());
            }
        }

        List<Item> items = new ArrayList<>(stock.values());
        items.sort(Comparator.comparing(Item::sku));
        System.out.println();
        System.out.printf("%-6s %-14s %-4s %4s %9s %s%n", "sku", "name", "bin", "qty", "handling", "flags");
        for (Item item : items) {
            System.out.printf("%-6s %-14s %-4s %4d %8d%s %s%n",
                    item.sku(), item.name(), item.bin(), item.qty(),
                    item.handlingCents(), "c", item.flags());
        }

        EnumMap<Flag, Integer> unitsByFlag = new EnumMap<>(Flag.class);
        EnumMap<Flag, Integer> chargeByFlag = new EnumMap<>(Flag.class);
        for (Flag flag : Flag.values()) {
            unitsByFlag.put(flag, 0);
            chargeByFlag.put(flag, 0);
        }
        for (Item item : items) {
            for (Flag flag : item.flags()) {
                unitsByFlag.merge(flag, item.qty(), Integer::sum);
                chargeByFlag.merge(flag, item.qty() * flag.cents, Integer::sum);
            }
        }
        System.out.println();
        for (Flag flag : Flag.values()) {
            System.out.printf("%-9s %-20s units=%3d charge=%d%n",
                    flag, flag.tag(), unitsByFlag.get(flag), chargeByFlag.get(flag));
        }

        EnumSet<Flag> sensitive = EnumSet.of(Flag.FRAGILE, Flag.HAZMAT);
        List<String> sensitiveNames = items.stream()
                .filter(item -> !java.util.Collections.disjoint(item.flags(), sensitive))
                .map(item -> item.sku() + ":" + item.flags())
                .collect(Collectors.toList());
        System.out.println("sensitive items: " + sensitiveNames);
        System.out.println("all flags: " + EnumSet.allOf(Flag.class));
        System.out.println("valueOf compare: " + Flag.valueOf("COLD").compareTo(Flag.COLD));

        EnumMap<Flag, Long> itemsPerFlag = items.stream()
                .flatMap(item -> item.flags().stream())
                .collect(Collectors.groupingBy(f -> f, () -> new EnumMap<>(Flag.class), Collectors.counting()));
        System.out.println("distinct items per flag: " + itemsPerFlag);
        int totalUnits = items.stream().mapToInt(Item::qty).sum();
        int totalHandling = items.stream().mapToInt(Item::handlingCents).sum();
        System.out.printf("total units=%d total handling=%.2f%n", totalUnits, totalHandling / 100.0);
        long low = items.stream().filter(item -> item.qty() < 15).count();
        System.out.println("low stock lines: " + low + " (" + items.stream()
                .filter(item -> item.qty() < 15).map(Item::sku).sorted().collect(Collectors.joining(", ")) + ")");
    }
}
