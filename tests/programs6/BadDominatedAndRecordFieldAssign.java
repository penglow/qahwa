import java.util.ArrayList;
import java.util.List;

public class BadDominatedAndRecordFieldAssign {
    sealed interface Notice permits Email, Sms {
    }

    record Email(String address, String subject) implements Notice {
        Email {
            if (address == null || !address.contains("@")) {
                throw new IllegalArgumentException("bad address");
            }
        }
    }

    record Sms(String number, String text) implements Notice {
        Sms {
            if (number == null || number.length() < 4) {
                throw new IllegalArgumentException("bad number");
            }
        }
    }

    record Ticket(String code, int cents) {
        Ticket {
            if (code == null || code.isBlank()) {
                throw new IllegalArgumentException("code required");
            }
            if (cents < 0) {
                throw new IllegalArgumentException("price cannot be negative");
            }
        }

        void discount() {
            cents = cents - 10;
        }

        String render() {
            return code + " " + cents + "c";
        }
    }

    static String describe(Object value) {
        return switch (value) {
            case Notice notice -> "notice";
            case Email email -> "email to " + email.address();
            default -> "unknown";
        };
    }

    static String describeNotice(Notice notice) {
        return switch (notice) {
            case Email(var address, var subject) -> address + ": " + subject;
            case Sms(var number, var text) -> number + ": " + text;
        };
    }

    public static void main(String[] args) {
        List<Notice> notices = new ArrayList<>(List.of(
                new Email("mira@harbor.example", "schedule"),
                new Sms("5550102", "arrived"),
                new Email("tavi@canal.example", "invoice")));
        System.out.println("notices: " + notices.size());
        for (Notice notice : notices) {
            System.out.println("  " + describeNotice(notice));
        }
        Ticket ticket = new Ticket("T1", 250);
        ticket.discount();
        System.out.println("ticket: " + ticket.render());
        System.out.println("describe text: " + describe("text"));
        System.out.println("describe email: " + describe(notices.get(0)));
        try {
            new Email("broken-address", "x");
        } catch (IllegalArgumentException e) {
            System.out.println("rejected: " + e.getMessage());
        }
        System.out.println("first: " + describeNotice(notices.get(0)));
        System.out.println("count: " + notices.size());
        System.out.println("emails: " + notices.stream().filter(n -> n instanceof Email).count());
    }
}
