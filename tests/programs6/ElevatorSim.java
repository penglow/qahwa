import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;

public class ElevatorSim {
    enum Direction {
        UP(1, "up"),
        DOWN(-1, "down"),
        IDLE(0, "idle");

        final int delta;
        final String label;

        Direction(int delta, String label) {
            this.delta = delta;
            this.label = label;
        }

        Direction opposite() {
            return switch (this) {
                case UP -> DOWN;
                case DOWN -> UP;
                case IDLE -> IDLE;
            };
        }

        boolean moving() {
            return delta != 0;
        }
    }

    record Call(int time, int from, int to) {
        Call {
            if (from == to) {
                throw new IllegalArgumentException("call starts and ends on the same floor");
            }
            if (from < 0 || from > 7 || to < 0 || to > 7) {
                throw new IllegalArgumentException("floor out of range");
            }
        }

        Direction direction() {
            return to > from ? Direction.UP : Direction.DOWN;
        }
    }

    record LogEntry(int tick, int floor, String action) {
    }

    static class Elevator {
        int floor;
        int target;
        Direction direction = Direction.IDLE;
        int riders;
        int trips;
        int floorsTravelled;
        final ArrayDeque<Call> waiting = new ArrayDeque<>();
        final List<LogEntry> log = new ArrayList<>();

        void accept(Call call, int tick) {
            if (direction == Direction.IDLE) {
                boardAt(call.from(), tick, call);
            } else {
                waiting.addLast(call);
            }
        }

        private void boardAt(int at, int tick, Call call) {
            floor = at;
            target = call.to();
            direction = call.direction();
            riders++;
            record(tick, "pickup at " + at + " -> " + call.to() + " (" + direction.label + ")");
        }

        void tick(int time) {
            if (direction == Direction.IDLE) {
                Call next = waiting.pollFirst();
                if (next != null) {
                    if (floor != next.from()) {
                        target = next.from();
                        direction = next.from() > floor ? Direction.UP : Direction.DOWN;
                        record(time, "reposition to pickup floor " + next.from());
                        waiting.addFirst(next);
                    } else {
                        boardAt(next.from(), time, next);
                    }
                }
                return;
            }
            if (floor == target) {
                if (riders > 0) {
                    record(time, "dropoff " + riders + " rider(s) at " + floor);
                    riders = 0;
                    trips++;
                }
                direction = Direction.IDLE;
                return;
            }
            floor += direction.delta;
            floorsTravelled++;
            record(time, "move " + direction.label + " to " + floor + (riders > 0 ? " carrying " + riders : ""));
            if (floor == target && riders > 0) {
                record(time, "arrived at " + floor + ", doors open");
                riders = 0;
                trips++;
                direction = Direction.IDLE;
            }
        }

        private void record(int tick, String action) {
            log.add(new LogEntry(tick, floor, action));
        }
    }

    public static void main(String[] args) {
        Random random = new Random(2026);
        Elevator elevator = new Elevator();
        int ticks = 36;
        int generated = 0;
        List<Call> calls = new ArrayList<>();
        for (int time = 1; time <= ticks; time++) {
            if (random.nextInt(5) <= 1) {
                int from = random.nextInt(8);
                int to = random.nextInt(8);
                if (from == to) {
                    to = (to + 3) % 8;
                }
                Call call = new Call(time, from, to);
                calls.add(call);
                elevator.accept(call, time);
                generated++;
            }
            elevator.tick(time);
        }
        System.out.println("direction enum: " + Direction.UP.opposite() + ", " + Direction.valueOf("DOWN").delta
                + ", moving=" + Direction.DOWN.moving() + ", idle=" + Direction.IDLE.moving());
        System.out.println("calls generated: " + generated + ", waiting: " + elevator.waiting.size());
        System.out.println("first call: " + calls.get(0) + " direction " + calls.get(0).direction());
        System.out.println();
        System.out.printf("%-4s %-6s %s%n", "tick", "floor", "event");
        for (LogEntry entry : elevator.log) {
            System.out.printf("%-4d %-6d %s%n", entry.tick(), entry.floor(), entry.action());
        }
        System.out.println();
        System.out.println("final floor: " + elevator.floor + ", direction: " + elevator.direction);
        System.out.println("trips finished: " + elevator.trips + ", floors travelled: " + elevator.floorsTravelled);
        Map<Integer, Long> visits = new TreeMap<>();
        for (LogEntry entry : elevator.log) {
            visits.merge(entry.floor(), 1L, Long::sum);
        }
        System.out.println("activity by floor: " + visits);
        calls.stream()
                .sorted(Comparator.comparingInt(Call::time))
                .limit(8)
                .forEach(call -> System.out.printf("  call t=%d %d->%d (%s)%n",
                        call.time(), call.from(), call.to(), call.direction().label));
        try {
            new Call(99, 3, 3);
        } catch (IllegalArgumentException e) {
            System.out.println("rejected call: " + e.getMessage());
        }
        var durations = elevator.log.stream().mapToInt(LogEntry::tick).summaryStatistics();
        System.out.println("log entries: " + durations.getCount() + ", tick span " + durations.getMin()
                + ".." + durations.getMax());
    }
}
