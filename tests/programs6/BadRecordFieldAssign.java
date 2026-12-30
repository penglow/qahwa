import java.util.ArrayList;
import java.util.List;

public class BadRecordFieldAssign {
    enum Kind {
        TOY("toy"),
        BOOK("book"),
        TOOL("tool");

        final String label;

        Kind(String label) {
            this.label = label;
        }
    }

    record Counter(String name, int value, Kind kind) {
        Counter {
            if (name == null || name.isBlank()) {
                throw new IllegalArgumentException("counter needs a name");
            }
            if (value < 0) {
                throw new IllegalArgumentException("value cannot be negative");
            }
        }

        void increment() {
            value = value + 1;
        }

        int doubled() {
            return value * 2;
        }

        String render() {
            return name + "=" + value + " (" + kind.label + ")";
        }
    }

    static int total(List<Counter> counters) {
        int sum = 0;
        for (Counter counter : counters) {
            sum += counter.value();
        }
        return sum;
    }

    public static void main(String[] args) {
        List<Counter> counters = new ArrayList<>(List.of(
                new Counter("pencils", 3, Kind.TOY),
                new Counter("novels", 7, Kind.BOOK),
                new Counter("drills", 2, Kind.TOOL)));
        try {
            counters.add(new Counter("broken", -1, Kind.TOY));
        } catch (IllegalArgumentException e) {
            System.out.println("rejected: " + e.getMessage());
        }
        System.out.println("kinds: " + List.of(Kind.values()));
        for (Counter counter : counters) {
            counter.increment();
            System.out.println("  " + counter.render() + " doubled=" + counter.doubled());
        }
        System.out.println("total: " + total(counters));
        System.out.println("valueOf compare: " + Kind.valueOf("BOOK").compareTo(Kind.TOY));
        System.out.println("first: " + counters.get(0));
    }
}
