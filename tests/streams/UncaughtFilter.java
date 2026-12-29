import java.util.*;
import java.util.stream.*;

/** A filter predicate throws and the exception ends the program. */
class UncaughtFilter {
    static List<Integer> prices() {
        List<Integer> prices = new ArrayList<>();
        prices.add(4);
        prices.add(7);
        prices.add(-1);
        prices.add(9);
        return prices;
    }

    public static void main(String[] args) {
        List<Integer> prices = prices();
        int limit = 10;
        System.out.println("prices " + prices);
        System.out.println("count " + prices.size());
        System.out.println("limit " + limit);
        int cheap = 0;
        for (int price : prices) {
            if (price > 0 && price <= limit) cheap++;
        }
        System.out.println("cheap before stream " + cheap);
        System.out.println("filtering");
        List<Integer> valid = prices.stream()
                .filter(p -> {
                    if (p < 0) throw new IllegalArgumentException("negative price " + p);
                    return p <= limit;
                })
                .toList();
        System.out.println("valid " + valid);
        System.out.println("done");
    }
}
