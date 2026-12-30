import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class CrashLedgerAudit {
    enum Kind {
        ASSET(true, "debit"),
        LIABILITY(false, "credit"),
        INCOME(false, "credit"),
        EXPENSE(true, "debit");

        final boolean debitSide;
        final String normal;

        Kind(boolean debitSide, String normal) {
            this.debitSide = debitSide;
            this.normal = normal;
        }

        long signed(long cents) {
            return debitSide ? cents : -cents;
        }

        String describe() {
            return name().toLowerCase() + " (" + normal + ")";
        }
    }

    record Account(String code, String title, Kind kind) {
        Account {
            if (code == null || code.length() != 3) {
                throw new IllegalArgumentException("account code " + code);
            }
            if (title == null || title.isBlank()) {
                throw new IllegalArgumentException("account title missing");
            }
        }

        String label() {
            return code + " " + title;
        }
    }

    record Posting(Account account, long cents, String memo) {
        Posting {
            if (cents == 0) {
                throw new IllegalArgumentException("zero posting for " + account.code());
            }
            if (memo == null || memo.isBlank()) {
                throw new IllegalArgumentException("memo missing");
            }
        }
    }

    static class AuditException extends RuntimeException {
        AuditException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    static class Ledger {
        private final Map<String, Account> accounts = new LinkedHashMap<>();
        private final List<Posting> postings = new ArrayList<>();

        void addAccount(Account account) {
            accounts.put(account.code(), account);
        }

        void post(String code, long cents, String memo) {
            Account account = accounts.get(code);
            if (account == null) {
                throw new IllegalArgumentException("unknown account " + code);
            }
            postings.add(new Posting(account, cents, memo));
        }

        Map<Kind, Long> totalsByKind() {
            Map<Kind, Long> totals = new LinkedHashMap<>();
            for (Kind kind : Kind.values()) {
                totals.put(kind, 0L);
            }
            for (Posting posting : postings) {
                totals.merge(posting.account().kind(), posting.cents(), Long::sum);
            }
            return totals;
        }

        Map<String, Long> balances() {
            Map<String, Long> result = new LinkedHashMap<>();
            for (Account account : accounts.values()) {
                result.put(account.code(), 0L);
            }
            for (Posting posting : postings) {
                result.merge(posting.account().code(), posting.account().kind().signed(posting.cents()), Long::sum);
            }
            return result;
        }

        long trialBalance() {
            long total = 0;
            for (Posting posting : postings) {
                total += posting.account().kind().signed(posting.cents());
            }
            return total;
        }

        void printSummary() {
            System.out.println("accounts:");
            for (Account account : accounts.values()) {
                System.out.printf("  %-14s %-18s %s%n", account.label(), account.kind().name(),
                        account.kind().describe());
            }
            System.out.println("postings:");
            for (int i = 0; i < postings.size(); i++) {
                Posting p = postings.get(i);
                System.out.printf("  %2d. %-4s %10d %-12s %s%n",
                        i + 1, p.account().code(), p.cents(), p.account().kind(), p.memo());
            }
            System.out.println("balances: " + balances());
            System.out.println("totals by kind: " + totalsByKind());
        }

        void audit() {
            long trial = trialBalance();
            System.out.println("trial balance: " + trial);
            if (trial != 0) {
                IllegalStateException cause = new IllegalStateException("last posting: " + postings.get(postings.size() - 1));
                throw new AuditException("ledger out of balance by " + trial, cause);
            }
            System.out.println("audit passed");
        }
    }

    public static void main(String[] args) {
        Ledger ledger = new Ledger();
        ledger.addAccount(new Account("101", "cash", Kind.ASSET));
        ledger.addAccount(new Account("110", "receivables", Kind.ASSET));
        ledger.addAccount(new Account("201", "payables", Kind.LIABILITY));
        ledger.addAccount(new Account("401", "sales", Kind.INCOME));
        ledger.addAccount(new Account("501", "rent", Kind.EXPENSE));
        ledger.post("101", 250000, "opening cash");
        ledger.post("401", 250000, "opening equity");
        ledger.post("501", 45000, "monthly rent");
        ledger.post("101", -45000, "rent payment");
        ledger.post("110", 80000, "invoice 14");
        ledger.post("401", 80000, "invoice 14 revenue");
        ledger.post("101", 30000, "invoice 14 partial");
        ledger.printSummary();
        try {
            ledger.post("999", 100, "bad account");
        } catch (IllegalArgumentException e) {
            System.out.println("posting failed: " + e.getMessage());
        }
        System.out.println("starting audit");
        ledger.audit();
        System.out.println("unreachable after audit");
    }
}
