import java.util.ArrayList;
import java.util.List;

public class BadNonFinalSubclass {
    static sealed class Account permits SavingsAccount {
        protected int cents;

        Account(int cents) {
            if (cents < 0) {
                throw new IllegalArgumentException("balance cannot be negative");
            }
            this.cents = cents;
        }

        int balance() {
            return cents;
        }

        void deposit(int amount) {
            if (amount <= 0) {
                throw new IllegalArgumentException("deposit must be positive");
            }
            cents += amount;
        }

        String render() {
            return String.format("$%d.%02d", cents / 100, cents % 100);
        }
    }

    static class SavingsAccount extends Account {
        private final int rateBasisPoints;

        SavingsAccount(int cents, int rateBasisPoints) {
            super(cents);
            this.rateBasisPoints = rateBasisPoints;
        }

        void addInterest() {
            cents += cents * rateBasisPoints / 10000;
        }

        @Override
        String render() {
            return super.render() + " savings@" + rateBasisPoints;
        }
    }

    public static void main(String[] args) {
        List<Account> accounts = new ArrayList<>();
        SavingsAccount first = new SavingsAccount(120000, 300);
        SavingsAccount second = new SavingsAccount(50000, 250);
        accounts.add(first);
        accounts.add(second);
        first.deposit(25000);
        second.addInterest();
        first.addInterest();
        System.out.println("accounts:");
        for (Account account : accounts) {
            System.out.println("  " + account.render());
        }
        System.out.println("total: " + accounts.stream().mapToInt(Account::balance).sum());
        try {
            first.deposit(-5);
        } catch (IllegalArgumentException e) {
            System.out.println("rejected: " + e.getMessage());
        }
        try {
            new SavingsAccount(-100, 100);
        } catch (IllegalArgumentException e) {
            System.out.println("rejected: " + e.getMessage());
        }
        System.out.println("first balance: " + first.balance());
        System.out.println("second balance: " + second.balance());
    }
}
