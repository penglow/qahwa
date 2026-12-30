import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class ParkingLot {
    enum VehicleType {
        MOTORCYCLE(2, 100),
        CAR(4, 200),
        TRUCK(6, 350);

        final int spotsNeeded;
        final int hourlyCents;

        VehicleType(int spotsNeeded, int hourlyCents) {
            this.spotsNeeded = spotsNeeded;
            this.hourlyCents = hourlyCents;
        }

        int feeFor(int minutes) {
            int hours = (minutes + 59) / 60;
            return hours * hourlyCents;
        }

        String label() {
            return name().toLowerCase();
        }
    }

    record Vehicle(String plate, VehicleType type) {
        Vehicle {
            if (plate == null || plate.length() < 4 || plate.length() > 7) {
                throw new IllegalArgumentException("bad plate: " + plate);
            }
            for (int i = 0; i < plate.length(); i++) {
                char ch = plate.charAt(i);
                if (!Character.isLetterOrDigit(ch) || Character.isLowerCase(ch)) {
                    throw new IllegalArgumentException("bad plate: " + plate);
                }
            }
        }
    }

    record Ticket(Vehicle vehicle, int spot, int entryMinute) {
    }

    sealed interface Event permits Arrive, Leave {
    }

    record Arrive(Vehicle vehicle, int minute) implements Event {
        Arrive {
            if (minute < 0) {
                throw new IllegalArgumentException("negative minute");
            }
        }
    }

    record Leave(String plate, int minute) implements Event {
        Leave {
            if (minute < 0) {
                throw new IllegalArgumentException("negative minute");
            }
        }
    }

    record Receipt(String plate, VehicleType type, int minutes, int cents) {
        String render() {
            return String.format("%-7s %-10s %3d min %6.2f", plate, type.label(), minutes, cents / 100.0);
        }
    }

    static class Lot {
        final int capacity;
        final List<Boolean> occupied = new ArrayList<>();
        final Map<String, Ticket> parked = new LinkedHashMap<>();
        final List<Receipt> receipts = new ArrayList<>();
        final Map<VehicleType, Integer> revenue = new LinkedHashMap<>();

        Lot(int capacity) {
            this.capacity = capacity;
            for (int i = 0; i < capacity; i++) {
                occupied.add(false);
            }
            for (VehicleType type : VehicleType.values()) {
                revenue.put(type, 0);
            }
        }

        private int findSpots(int needed) {
            int run = 0;
            for (int i = 0; i < capacity; i++) {
                if (occupied.get(i)) {
                    run = 0;
                } else {
                    run++;
                    if (run == needed) {
                        return i - needed + 1;
                    }
                }
            }
            return -1;
        }

        String apply(Event event) {
            return switch (event) {
                case Arrive(var vehicle, var minute) when parked.containsKey(vehicle.plate()) ->
                        "already inside: " + vehicle.plate();
                case Arrive(var vehicle, var minute) when findSpots(vehicle.type().spotsNeeded) < 0 ->
                        "lot full for " + vehicle.plate() + " (" + vehicle.type().label() + " needs "
                                + vehicle.type().spotsNeeded + ")";
                case Arrive(var vehicle, var minute) -> {
                    int start = findSpots(vehicle.type().spotsNeeded);
                    for (int i = start; i < start + vehicle.type().spotsNeeded; i++) {
                        occupied.set(i, true);
                    }
                    parked.put(vehicle.plate(), new Ticket(vehicle, start, minute));
                    yield "parked " + vehicle.plate() + " (" + vehicle.type().label() + ") at spot " + start;
                }
                case Leave(var plate, var minute) -> {
                    Ticket ticket = parked.remove(plate);
                    if (ticket == null) {
                        yield "not parked: " + plate;
                    }
                    int minutes = Math.max(0, minute - ticket.entryMinute());
                    int cents = ticket.vehicle().type().feeFor(minutes);
                    for (int i = ticket.spot(); i < ticket.spot() + ticket.vehicle().type().spotsNeeded; i++) {
                        occupied.set(i, false);
                    }
                    receipts.add(new Receipt(plate, ticket.vehicle().type(), minutes, cents));
                    revenue.merge(ticket.vehicle().type(), cents, Integer::sum);
                    yield "left " + plate + " after " + minutes + " min, fee " + cents;
                }
            };
        }
    }

    public static void main(String[] args) {
        Lot lot = new Lot(10);
        List<Event> events = new ArrayList<>(List.of(
                new Arrive(new Vehicle("CAR101", VehicleType.CAR), 0),
                new Arrive(new Vehicle("TRK202", VehicleType.TRUCK), 5),
                new Arrive(new Vehicle("MOTO3", VehicleType.MOTORCYCLE), 10),
                new Arrive(new Vehicle("CAR404", VehicleType.CAR), 20),
                new Leave("CAR101", 75),
                new Arrive(new Vehicle("CAR101", VehicleType.CAR), 90),
                new Leave("TRK202", 200),
                new Arrive(new Vehicle("TRK555", VehicleType.TRUCK), 210),
                new Leave("MOTO3", 50),
                new Leave("CAR404", 100),
                new Leave("CAR101", 150),
                new Arrive(new Vehicle("CAR999", VehicleType.CAR), 250)));
        try {
            events.add(new Arrive(new Vehicle("bad", VehicleType.CAR), 10));
        } catch (IllegalArgumentException e) {
            System.out.println("invalid vehicle: " + e.getMessage());
        }
        System.out.println("vehicle classes: Vehicle, Event");
        System.out.println("lot capacity: " + lot.capacity);
        for (Event event : events) {
            System.out.println("  " + lot.apply(event));
        }
        System.out.println();
        System.out.println("receipts:");
        for (Receipt receipt : lot.receipts) {
            System.out.println("  " + receipt.render());
        }
        int total = lot.revenue.values().stream().mapToInt(Integer::intValue).sum();
        System.out.println("revenue by type: " + lot.revenue);
        System.out.printf("total revenue: %.2f%n", total / 100.0);
        System.out.println("still parked: " + lot.parked.keySet());
        System.out.println("free spots: " + lot.occupied.stream().filter(b -> !b).count());
        Optional<Receipt> biggest = lot.receipts.stream().max((a, b) -> Integer.compare(a.cents(), b.cents()));
        System.out.println("biggest fee: " + biggest.map(Receipt::render).orElse("none"));
        long cars = lot.receipts.stream().filter(r -> r.type() == VehicleType.CAR).count();
        System.out.println("car receipts: " + cars + ", truck receipts: "
                + lot.receipts.stream().filter(r -> r.type() == VehicleType.TRUCK).count());
        double averageMinutes = lot.receipts.stream().mapToInt(Receipt::minutes).average().orElse(0.0);
        System.out.printf("average stay: %.1f minutes%n", averageMinutes);
        System.out.println("type compare: " + VehicleType.TRUCK.compareTo(VehicleType.CAR)
                + " ordinal CAR=" + VehicleType.CAR.ordinal());
    }
}
