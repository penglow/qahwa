import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class VendingMachine {
    enum State {
        IDLE, CREDIT, DISPENSING
    }

    enum Product {
        TEA(120, 4, "T"),
        COFFEE(180, 3, "C"),
        JUICE(150, 2, "J"),
        WATER(90, 5, "W");

        final int price;
        int stock;
        final String code;

        Product(int price, int stock, String code) {
            this.price = price;
            this.stock = stock;
            this.code = code;
        }

        boolean available() {
            return stock > 0;
        }
    }

    enum Coin {
        FIVE(5, "5c"),
        TEN(10, "10c"),
        TWENTY(20, "20c"),
        FIFTY(50, "50c");

        final int cents;
        final String label;

        Coin(int cents, String label) {
            this.cents = cents;
            this.label = label;
        }
    }

    sealed interface Event permits InsertCoin, Pick, Cancel {
    }

    record InsertCoin(Coin coin) implements Event {
    }

    record Pick(Product product) implements Event {
    }

    record Cancel() implements Event {
    }

    static class Machine {
        State state = State.IDLE;
        int credit;
        int sales;
        int revenue;
        final Map<Coin, Integer> box = new LinkedHashMap<>();
        final List<String> journal = new ArrayList<>();

        Machine() {
            for (Coin coin : Coin.values()) {
                box.put(coin, 4);
            }
        }

        String step(Event event) {
            String result = switch (event) {
                case InsertCoin(var coin) -> {
                    credit += coin.cents;
                    box.merge(coin, 1, Integer::sum);
                    state = State.CREDIT;
                    yield "inserted " + coin.label + ", credit " + credit;
                }
                case Cancel c -> {
                    if (credit == 0) {
                        state = State.IDLE;
                        yield "nothing to refund";
                    }
                    int refund = credit;
                    credit = 0;
                    state = State.IDLE;
                    yield "refunded " + refund;
                }
                case Pick(var product) when !product.available() -> {
                    state = credit > 0 ? State.CREDIT : State.IDLE;
                    yield "sold out: " + product;
                }
                case Pick(var product) when credit < product.price -> {
                    state = State.CREDIT;
                    yield "need " + (product.price - credit) + " more for " + product;
                }
                case Pick(var product) -> {
                    state = State.DISPENSING;
                    product.stock--;
                    sales++;
                    revenue += product.price;
                    int change = credit - product.price;
                    credit = 0;
                    String changeText = giveChange(change);
                    state = State.IDLE;
                    yield "dispensed " + product + " (" + product.code + "), change " + changeText;
                }
            };
            journal.add(result);
            return result;
        }

        private String giveChange(int amount) {
            if (amount == 0) {
                return "none";
            }
            StringBuilder sb = new StringBuilder();
            int left = amount;
            Coin[] coins = Coin.values();
            for (int i = coins.length - 1; i >= 0; i--) {
                Coin coin = coins[i];
                while (left >= coin.cents && box.getOrDefault(coin, 0) > 0) {
                    left -= coin.cents;
                    box.put(coin, box.get(coin) - 1);
                    if (sb.length() > 0) {
                        sb.append('+');
                    }
                    sb.append(coin.label);
                }
            }
            return sb.length() == 0 ? "none" : sb.toString();
        }
    }

    public static void main(String[] args) {
        Machine machine = new Machine();
        List<Event> events = List.of(
                new Pick(Product.TEA),
                new InsertCoin(Coin.FIFTY),
                new InsertCoin(Coin.FIFTY),
                new InsertCoin(Coin.FIFTY),
                new Pick(Product.TEA),
                new InsertCoin(Coin.TWENTY),
                new InsertCoin(Coin.TWENTY),
                new Pick(Product.COFFEE),
                new InsertCoin(Coin.TEN),
                new Cancel(),
                new InsertCoin(Coin.FIFTY),
                new InsertCoin(Coin.FIFTY),
                new Pick(Product.JUICE),
                new InsertCoin(Coin.FIFTY),
                new InsertCoin(Coin.TWENTY),
                new InsertCoin(Coin.TWENTY),
                new Pick(Product.WATER),
                new Pick(Product.WATER),
                new Pick(Product.WATER),
                new Pick(Product.WATER),
                new Pick(Product.WATER),
                new Pick(Product.WATER));

        System.out.println("state enum: " + State.values().length + " states, " + State.valueOf("CREDIT").ordinal());
        System.out.println("products: " + Product.values().length + ", coins: " + Coin.values().length);
        int step = 1;
        for (Event event : events) {
            String outcome = machine.step(event);
            System.out.printf("%2d. %-28s -> [%-11s] %s%n", step++, event, machine.state, outcome);
        }

        System.out.println();
        System.out.println("journal lines: " + machine.journal.size());
        System.out.println("sales: " + machine.sales + ", revenue: " + machine.revenue);
        System.out.printf("%-8s %-6s %-6s %-6s %s%n", "product", "price", "stock", "code", "available");
        for (Product product : Product.values()) {
            System.out.printf("%-8s %-6d %-6d %-6s %s%n",
                    product, product.price, product.stock, product.code, product.available());
        }
        System.out.println("coin box:");
        for (Coin coin : Coin.values()) {
            System.out.printf("  %-4s %d%n", coin.label, machine.box.get(coin));
        }
        System.out.println("last outcome: " + machine.journal.get(machine.journal.size() - 1));
        System.out.println("product compare: " + Product.COFFEE.compareTo(Product.TEA)
                + ", coin ordinal TEN=" + Coin.TEN.ordinal());
        var summary = new StringBuilder();
        for (Product product : Product.values()) {
            summary.append(product.code).append('=').append(product.stock).append(' ');
        }
        System.out.println("stock codes: " + summary.toString().trim());
    }
}
