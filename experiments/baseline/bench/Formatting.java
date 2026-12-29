// Lines of a table: text, whole numbers with separators, and rounded decimals.
public class Formatting {
    public static void main(String[] args) {
        long check = 0;
        double price = 1.37;
        for (int i = 0; i < 6_000; i++) {
            String line = String.format("%-12s|%6d|%,12d|%10.2f|%05.1f%%", "item" + i % 100, i, i * 7919L, price, i % 1000 / 10.0);
            check = check * 31 + line.hashCode();
            price = price * 1.01 + 0.77;
            if (price > 1e7) price = 1.37;
        }
        System.out.println(check);
        for (int i = 0; i < 1_000; i++) System.out.printf("%4d %8.3f %s%n", i, i / 7.0, i % 2 == 0);
    }
}
