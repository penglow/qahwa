// An uncaught exception inside a compact constructor: the trace names <init> and the line that throws
// (JLS 8.10.4.2).
class UncaughtCompactThrows {
    static StringBuilder log = new StringBuilder();

    record Account(int id, int balance) {
        Account {
            log.append("open " + id + " " + balance + " ");
            if (balance < 0) {
                throw new IllegalArgumentException("negative balance for " + id);
            }
        }

        int doubled() {
            return balance * 2;
        }

        boolean richerThan(Account other) {
            return balance > other.balance;
        }
    }

    static Account open(int id, int balance) {
        Account account = new Account(id, balance);
        log.append("ok " + account.doubled() + " ");
        return account;
    }

    public static void main(String[] args) {
        Account first = open(1, 100);
        Account second = open(2, 50);
        System.out.println(first);
        System.out.println(second);
        System.out.println(first.richerThan(second));
        System.out.println("log: " + log);
        log.setLength(0);
        System.out.println("about to fail");
        open(3, -5);
        System.out.println("never reached " + log);
    }
}
