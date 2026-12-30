// needs EnumMap, EnumSet and class literals
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public class BankLedger {
    enum AccountKind {
        CHECKING(0.0, "everyday", 200),
        SAVINGS(0.03, "reserve", 0),
        CREDIT(0.18, "borrowing", 500);

        final double rate;
        final String label;
        final int monthlyFeeCents;

        AccountKind(double rate, String label, int monthlyFeeCents) {
            this.rate = rate;
            this.label = label;
            this.monthlyFeeCents = monthlyFeeCents;
        }

        long project(long cents) {
            return Math.round(cents * (1.0 + rate));
        }

        String describe() {
            return name().toLowerCase() + " (" + label + ")";
        }
    }

    sealed interface Txn permits Deposit, Withdrawal, Transfer {}

    record Deposit(String account, int cents, String note) implements Txn {
        Deposit {
            if (cents <= 0) {
                throw new IllegalArgumentException("deposit must be positive");
            }
        }
    }

    record Withdrawal(String account, int cents, String note) implements Txn {
        Withdrawal {
            if (cents <= 0) {
                throw new IllegalArgumentException("withdrawal must be positive");
            }
        }
    }

    record Transfer(String from, String to, int cents) implements Txn {
        Transfer {
            if (from.equals(to)) {
                throw new IllegalArgumentException("transfer needs two accounts");
            }
            if (cents <= 0) {
                throw new IllegalArgumentException("transfer must be positive");
            }
        }
    }

    static class Account {
        final String id;
        final AccountKind kind;
        long balance;

        Account(String id, AccountKind kind, long opening) {
            this.id = id;
            this.kind = kind;
            this.balance = opening;
        }

        String id() {
            return id;
        }

        AccountKind kind() {
            return kind;
        }

        long balance() {
            return balance;
        }
    }

    static String apply(Txn txn, Map<String, Account> accounts) {
        return switch (txn) {
            case Deposit(var acct, var cents, var note) -> {
                Account a = accounts.get(acct);
                if (a == null) {
                    yield "rejected deposit: unknown account " + acct;
                }
                a.balance += cents;
                yield "deposit " + cents + " to " + acct + " (" + note + ")";
            }
            case Withdrawal(var acct, var cents, var note) -> {
                Account a = accounts.get(acct);
                if (a == null) {
                    yield "rejected withdrawal: unknown account " + acct;
                }
                if (a.balance < cents) {
                    yield "declined withdrawal " + cents + " from " + acct + " (" + note + ")";
                }
                a.balance -= cents;
                yield "withdrawal " + cents + " from " + acct + " (" + note + ")";
            }
            case Transfer(var from, var to, var cents) -> {
                Account source = accounts.get(from);
                Account target = accounts.get(to);
                if (source == null || target == null) {
                    yield "rejected transfer: missing account";
                }
                if (source.balance < cents) {
                    yield "declined transfer " + cents + " " + from + " -> " + to;
                }
                source.balance -= cents;
                target.balance += cents;
                yield "transfer " + cents + " " + from + " -> " + to;
            }
        };
    }

    static String money(long cents) {
        return String.format("$%d.%02d", cents / 100, Math.abs(cents % 100));
    }

    public static void main(String[] args) {
        Map<String, Account> accounts = new LinkedHashMap<>();
        accounts.put("A1", new Account("A1", AccountKind.CHECKING, 120000));
        accounts.put("A2", new Account("A2", AccountKind.SAVINGS, 480000));
        accounts.put("A3", new Account("A3", AccountKind.CREDIT, -35000));
        accounts.put("A4", new Account("A4", AccountKind.SAVINGS, 96000));

        System.out.println("entry types: " + Deposit.class.getSimpleName() + ", "
                + Withdrawal.class.getSimpleName() + ", " + Transfer.class.getSimpleName());
        System.out.println("kind class: " + AccountKind.class.getSimpleName() + " / " + AccountKind.class.getName());

        List<Txn> txns = new ArrayList<>(List.of(
                new Deposit("A1", 25000, "payroll"),
                new Withdrawal("A2", 40000, "rent"),
                new Transfer("A1", "A2", 15000),
                new Withdrawal("A1", 900000, "car"),
                new Deposit("A3", 50000, "repayment"),
                new Transfer("A4", "A3", 20000),
                new Deposit("A2", 12500, "interest")));
        try {
            txns.add(new Transfer("A1", "A1", 100));
        } catch (IllegalArgumentException e) {
            System.out.println("rejected at creation: " + e.getMessage());
        }
        try {
            txns.add(new Withdrawal("A1", 0, "empty"));
        } catch (IllegalArgumentException e) {
            System.out.println("rejected at creation: " + e.getMessage());
        }

        for (Txn t : txns) {
            System.out.println("  " + apply(t, accounts));
        }

        EnumMap<AccountKind, Integer> counts = new EnumMap<>(AccountKind.class);
        EnumMap<AccountKind, Long> totals = accounts.values().stream()
                .collect(Collectors.groupingBy(Account::kind,
                        () -> new EnumMap<>(AccountKind.class),
                        Collectors.summingLong(Account::balance)));
        for (AccountKind kind : AccountKind.values()) {
            counts.put(kind, 0);
        }
        for (Account a : accounts.values()) {
            counts.merge(a.kind(), 1, Integer::sum);
        }

        EnumSet<AccountKind> feeCharged = EnumSet.of(AccountKind.CHECKING, AccountKind.CREDIT);
        EnumSet<AccountKind> noFee = EnumSet.complementOf(feeCharged);
        System.out.println("fee charged kinds: " + feeCharged);
        System.out.println("free kinds: " + noFee);

        System.out.println();
        System.out.printf("%-4s %-10s %12s %12s %8s%n", "id", "kind", "balance", "next year", "fee");
        for (Account a : accounts.values()) {
            long projected = noFee.contains(a.kind()) ? a.kind().project(a.balance()) : a.balance();
            System.out.printf("%-4s %-10s %12s %12s %8s%n",
                    a.id(), a.kind().name(), money(a.balance()), money(projected),
                    money(feeCharged.contains(a.kind()) ? a.kind().monthlyFeeCents : 0));
        }

        System.out.println();
        for (AccountKind kind : AccountKind.values()) {
            System.out.printf("%s: %d accounts, total %s, rate %.2f, %s%n",
                    kind, counts.get(kind), money(totals.getOrDefault(kind, 0L)),
                    kind.rate, kind.describe());
        }
        System.out.println("valueOf order: " + AccountKind.valueOf("SAVINGS").compareTo(AccountKind.CHECKING));
        System.out.println("ordinals: " + AccountKind.CHECKING.ordinal() + " "
                + AccountKind.SAVINGS.ordinal() + " " + AccountKind.CREDIT.ordinal());

        Optional<Account> richest = accounts.values().stream()
                .max(Comparator.comparingLong(Account::balance));
        System.out.println("richest: " + richest.map(a -> a.id() + " " + money(a.balance())).orElse("none"));
        long net = accounts.values().stream().mapToLong(Account::balance).sum();
        System.out.println("net position: " + money(net));
    }
}
