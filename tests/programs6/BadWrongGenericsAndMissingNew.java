import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BadWrongGenericsAndMissingNew {
    enum Unit {
        KILOGRAM("kg"),
        LITRE("l"),
        PIECE("pc");

        final String symbol;

        Unit(String symbol) {
            this.symbol = symbol;
        }

        boolean measured() {
            return this != PIECE;
        }
    }

    record Product(String sku, String name, Unit unit) {
        Product {
            if (sku == null || sku.length() < 3) {
                throw new IllegalArgumentException("bad sku");
            }
            if (name == null || name.isBlank()) {
                throw new IllegalArgumentException("name required");
            }
        }

        String render() {
            return sku + " " + name + " [" + unit.symbol + "]";
        }
    }

    record Point(int x, int y) {
        int sum() {
            return x + y;
        }
    }

    static Map<String, Integer> defaultStock() {
        Map<String, Integer> stock = new HashMap<String, String>();
        return stock;
    }

    static Point origin() {
        Point p = Point(0, 0);
        return p;
    }

    static int sumStock(Map<String, Integer> stock) {
        int total = 0;
        for (int value : stock.values()) {
            total += value;
        }
        return total;
    }

    public static void main(String[] args) {
        List<Product> products = new ArrayList<>(List.of(
                new Product("PRD1", "rice", Unit.KILOGRAM),
                new Product("PRD2", "juice", Unit.LITRE),
                new Product("PRD3", "mug", Unit.PIECE)));
        Map<String, Integer> stock = defaultStock();
        stock.put("PRD1", 12);
        stock.put("PRD2", 8);
        stock.put("PRD3", 15);
        System.out.println("units: " + List.of(Unit.values()));
        for (Product product : products) {
            System.out.println("  " + product.render() + " measured=" + product.unit().measured());
        }
        System.out.println("stock total: " + sumStock(stock));
        Point base = origin();
        System.out.println("origin sum: " + base.sum());
        System.out.println("valueOf compare: " + Unit.valueOf("LITRE").compareTo(Unit.KILOGRAM));
        try {
            new Product("X", "bad", Unit.PIECE);
        } catch (IllegalArgumentException e) {
            System.out.println("rejected: " + e.getMessage());
        }
        System.out.println("products: " + products.size());
        System.out.println("stock keys: " + stock.keySet());
    }
}
