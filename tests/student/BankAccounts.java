// Uses: classes, custom exception, finally, ArrayList, String.format
import java.util.*;
public class BankAccounts {
    static class InsufficientFunds extends Exception {
        InsufficientFunds(String m) { super(m); }
    }
    static class Account {
        private final String owner;
        private double balance;
        Account(String owner, double b) { this.owner = owner; balance = b; }
        void withdraw(double x) throws InsufficientFunds {
            if (x > balance) throw new InsufficientFunds(owner + " lacks " + (x - balance));
            balance -= x;
        }
        public String toString() { return String.format("%-6s|%8.2f", owner, balance); }
    }
    public static void main(String[] args) {
        List<Account> list = new ArrayList<>();
        list.add(new Account("Amal", 100));
        list.add(new Account("Omar", 42.5));
        for (Account a : list) {
            try {
                a.withdraw(60);
                System.out.println("ok " + a);
            } catch (InsufficientFunds e) {
                System.out.println(e.getMessage());
            } finally {
                System.out.println("done " + a);
            }
        }
    }
}
