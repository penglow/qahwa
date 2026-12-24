// Uses: uncaught custom exception, finally before death
import java.util.*;
public class UncaughtCustom {
    static class OutOfStock extends RuntimeException {
        OutOfStock(String item) { super("no more " + item); }
    }
    static Map<String, Integer> stock = new HashMap<>();
    static void take(String item) {
        int n = stock.getOrDefault(item, 0);
        if (n == 0) throw new OutOfStock(item);
        stock.put(item, n - 1);
        System.out.println("took " + item + ", left " + (n - 1));
    }
    public static void main(String[] args) {
        stock.put("pen", 2);
        stock.put("ink", 1);
        try {
            take("pen");
            take("ink");
            take("pen");
            take("ink");
        } finally {
            System.out.println("closing " + stock);
        }
        System.out.println("never");
    }
}
