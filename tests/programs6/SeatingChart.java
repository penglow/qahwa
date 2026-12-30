// needs EnumMap, EnumSet and class literals
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;

public class SeatingChart {
    enum Day {
        MON("Mon", true),
        TUE("Tue", true),
        WED("Wed", true),
        THU("Thu", true),
        FRI("Fri", true),
        SAT("Sat", false),
        SUN("Sun", false);

        final String label;
        final boolean open;

        Day(String label, boolean open) {
            this.label = label;
            this.open = open;
        }

        boolean weekday() {
            return ordinal() < 5;
        }

        boolean weekend() {
            return !open;
        }
    }

    record Seat(char row, int number) implements Comparable<Seat> {
        Seat {
            if (row < 'A' || row > 'G') {
                throw new IllegalArgumentException("bad row " + row);
            }
            if (number < 1 || number > 8) {
                throw new IllegalArgumentException("bad seat number " + number);
            }
        }

        @Override
        public int compareTo(Seat other) {
            return row != other.row ? Character.compare(row, other.row) : Integer.compare(number, other.number);
        }

        @Override
        public String toString() {
            return "" + row + number;
        }
    }

    record Reservation(String guest, Seat seat, Day day, int party) {
        Reservation {
            if (guest == null || guest.isBlank()) {
                throw new IllegalArgumentException("guest missing");
            }
            if (party < 1 || party > 6) {
                throw new IllegalArgumentException("party size " + party);
            }
        }
    }

    sealed interface Request permits Book, Cancel {
    }

    record Book(Reservation reservation) implements Request {
    }

    record Cancel(Seat seat, Day day) implements Request {
    }

    static class Chart {
        private final EnumMap<Day, TreeMap<Seat, Reservation>> tables = new EnumMap<>(Day.class);

        Chart() {
            for (Day day : Day.values()) {
                tables.put(day, new TreeMap<>());
            }
        }

        String book(Reservation reservation) {
            TreeMap<Seat, Reservation> seats = tables.get(reservation.day());
            if (!reservation.day().open) {
                return "closed on " + reservation.day();
            }
            if (seats.containsKey(reservation.seat())) {
                return "taken: " + reservation.seat() + " on " + reservation.day();
            }
            seats.put(reservation.seat(), reservation);
            return "booked " + reservation.seat() + " for " + reservation.guest() + " on " + reservation.day();
        }

        String cancel(Seat seat, Day day) {
            Reservation removed = tables.get(day).remove(seat);
            return removed == null ? "nothing to cancel at " + seat + " on " + day
                    : "cancelled " + removed.guest() + " at " + seat + " on " + day;
        }

        int count(Day day) {
            return tables.get(day).size();
        }

        List<Reservation> all(Day day) {
            return new ArrayList<>(tables.get(day).values());
        }
    }

    public static void main(String[] args) {
        Chart chart = new Chart();
        EnumSet<Day> weekdays = EnumSet.range(Day.MON, Day.FRI);
        EnumSet<Day> weekend = EnumSet.of(Day.SAT, Day.SUN);
        List<Request> requests = new ArrayList<>();
        requests.add(new Book(new Reservation("mira", new Seat('A', 1), Day.MON, 2)));
        requests.add(new Book(new Reservation("tavi", new Seat('B', 3), Day.MON, 4)));
        requests.add(new Book(new Reservation("jules", new Seat('A', 1), Day.TUE, 3)));
        requests.add(new Book(new Reservation("noor", new Seat('C', 2), Day.SAT, 2)));
        requests.add(new Cancel(new Seat('B', 3), Day.MON));
        requests.add(new Book(new Reservation("sara", new Seat('B', 3), Day.MON, 5)));
        requests.add(new Book(new Reservation("omar", new Seat('D', 8), Day.WED, 1)));
        requests.add(new Book(new Reservation("lina", new Seat('G', 5), Day.SUN, 2)));
        try {
            requests.add(new Book(new Reservation("bad", new Seat('Z', 1), Day.MON, 1)));
        } catch (IllegalArgumentException e) {
            System.out.println("invalid seat: " + e.getMessage());
        }
        try {
            requests.add(new Book(new Reservation("big", new Seat('A', 2), Day.TUE, 9)));
        } catch (IllegalArgumentException e) {
            System.out.println("invalid party: " + e.getMessage());
        }

        System.out.println("booking classes: " + Reservation.class.getSimpleName() + ", "
                + Request.class.getSimpleName() + ", day class " + Day.class.getName());
        System.out.println("weekdays: " + weekdays);
        System.out.println("weekend: " + weekend);
        System.out.println("closed days: " + EnumSet.allOf(Day.class).stream().filter(d -> !d.open).collect(Collectors.toList()));

        for (Request request : requests) {
            String result = switch (request) {
                case Book(Reservation(var guest, var seat, var day, var party)) when weekend.contains(day) && party > 2 ->
                        "warning: large weekend party " + party + " for " + guest + " -> " + chart.book(new Reservation(guest, seat, day, party));
                case Book(Reservation(var guest, var seat, var day, var party)) ->
                        chart.book(new Reservation(guest, seat, day, party));
                case Cancel(var seat, var day) -> chart.cancel(seat, day);
            };
            System.out.println("  " + result);
        }

        System.out.println();
        System.out.printf("%-5s %-8s %s%n", "day", "seats", "reservations");
        int totalSeats = 0;
        EnumMap<Day, Integer> seatCounts = new EnumMap<>(Day.class);
        for (Day day : Day.values()) {
            seatCounts.put(day, chart.count(day));
            totalSeats += chart.count(day);
            String names = chart.all(day).stream()
                    .map(r -> r.seat() + ":" + r.guest() + "(" + r.party() + ")")
                    .collect(Collectors.joining(" "));
            System.out.printf("%-5s %-8d %s%n", day, chart.count(day), names.isEmpty() ? "-" : names);
        }
        System.out.println("total reservations: " + totalSeats);
        System.out.println("seat counts: " + seatCounts);
        Optional<Day> busiest = seatCounts.entrySet().stream()
                .filter(e -> e.getValue() > 0)
                .max(Comparator.<Map.Entry<Day, Integer>>comparingInt(Map.Entry::getValue)
                        .thenComparing(e -> e.getKey().ordinal()))
                .map(Map.Entry::getKey);
        System.out.println("busiest day: " + busiest.map(d -> d + " (" + d.label + ")").orElse("none"));
        long weekendSeats = chart.all(Day.SAT).size() + chart.all(Day.SUN).size();
        System.out.println("weekend reservations: " + weekendSeats + " of " + totalSeats);
        System.out.println("day compare: " + Day.valueOf("FRI").compareTo(Day.MON) + ", ordinal of SUN=" + Day.SUN.ordinal());
        System.out.println("class literals: " + Seat.class.getSimpleName() + " " + Day.class.getSimpleName()
                + " " + (Seat.class == new Seat('A', 1).getClass()));
    }
}
