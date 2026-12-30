import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class BadEnumConstantName {
    enum Priority {
        LOW(1, "low", 24),
        MEDIUM(2, "medium", 12),
        HIGH(3, "high", 4),
        URGENT(4, "urgent", 1);

        final int rank;
        final String label;
        final int dueHours;

        Priority(int rank, String label, int dueHours) {
            this.rank = rank;
            this.label = label;
            this.dueHours = dueHours;
        }

        boolean urgent() {
            return rank >= 3;
        }

        String badge() {
            return "[" + label.toUpperCase() + "]";
        }
    }

    record Ticket(int id, String subject, Priority priority) {
        Ticket {
            if (id <= 0) {
                throw new IllegalArgumentException("ticket id must be positive");
            }
            if (subject == null || subject.isBlank()) {
                throw new IllegalArgumentException("subject required");
            }
        }

        String render() {
            return "#" + id + " " + priority.badge() + " " + subject + " due in " + priority.dueHours + "h";
        }
    }

    static String explain(Priority priority) {
        return switch (priority) {
            case LOW -> "whenever there is time";
            case MEDIUM -> "this week";
            case HIGH -> "today";
            case URGENT -> "drop everything";
        };
    }

    static Priority fromLabel(String text) {
        String clean = text.strip().toLowerCase();
        for (Priority priority : Priority.values()) {
            if (priority.label.equals(clean)) {
                return priority;
            }
        }
        return Priority.HIGHT;
    }

    public static void main(String[] args) {
        List<Ticket> tickets = new ArrayList<>(List.of(
                new Ticket(1, "printer jam", Priority.LOW),
                new Ticket(2, "login issue", Priority.MEDIUM),
                new Ticket(3, "billing outage", Priority.URGENT),
                new Ticket(4, "slow reports", Priority.HIGH)));
        System.out.println("priorities: " + List.of(Priority.values()));
        Priority picked = fromLabel("high");
        System.out.println("picked: " + picked + " rank=" + picked.rank + " urgent=" + picked.urgent());
        Map<Priority, Integer> count = new LinkedHashMap<>();
        for (Priority priority : Priority.values()) {
            count.put(priority, 0);
        }
        for (Ticket ticket : tickets) {
            count.merge(ticket.priority(), 1, Integer::sum);
            System.out.println("  " + ticket.render() + " -> " + explain(ticket.priority()));
        }
        System.out.println("counts: " + count);
        try {
            new Ticket(0, "bad", Priority.LOW);
        } catch (IllegalArgumentException e) {
            System.out.println("rejected: " + e.getMessage());
        }
        System.out.println("valueOf compare: " + Priority.valueOf("HIGH").compareTo(Priority.MEDIUM));
        System.out.println("urgent tickets: " + tickets.stream().filter(t -> t.priority().urgent()).count());
        System.out.println("first: " + tickets.get(0).render());
    }
}
