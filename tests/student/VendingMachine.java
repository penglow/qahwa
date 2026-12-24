// Uses: switch expression on strings, custom exception, finally
public class VendingMachine {
    static class NotEnoughMoney extends Exception {
        final int missing;
        NotEnoughMoney(int m) { super("need " + m + " more"); missing = m; }
    }
    static int credit;
    static int price(String code) {
        return switch (code) {
            case "A1" -> 125;
            case "B2" -> 80;
            case "C3", "C4" -> 200;
            default -> throw new IllegalArgumentException("bad code: " + code);
        };
    }
    static void buy(String code) throws NotEnoughMoney {
        int p = price(code);
        if (credit < p) throw new NotEnoughMoney(p - credit);
        credit -= p;
        System.out.println("vend " + code);
    }
    public static void main(String[] args) {
        credit = 300;
        for (String c : new String[]{"A1", "C3", "B2", "Z9", "B2", "B2"}) {
            try {
                buy(c);
            } catch (NotEnoughMoney e) {
                System.out.println(e.getMessage() + " (" + e.missing + ")");
            } catch (IllegalArgumentException e) {
                System.out.println(e.getMessage());
            } finally {
                System.out.println("credit " + credit);
            }
        }
    }
}
