import java.util.Comparator;
import java.util.PriorityQueue;

/** A small event simulation driven by a `PriorityQueue` ordered by time and name. */
class EventQueue {
    static class Event {
        final int time;
        final String name;

        Event(int time, String name) {
            this.time = time;
            this.name = name;
        }

        public String toString() {
            return time + ":" + name;
        }
    }

    public static void main(String[] args) {
        Comparator<Event> order = (a, b) -> {
            int byTime = Integer.compare(a.time, b.time);
            return byTime != 0 ? byTime : a.name.compareTo(b.name);
        };
        PriorityQueue<Event> events = new PriorityQueue<>(order);
        events.add(new Event(5, "close door"));
        events.add(new Event(1, "open door"));
        events.add(new Event(3, "guest arrives"));
        events.add(new Event(3, "phone rings"));
        events.add(new Event(7, "lights off"));

        System.out.println("initial queue " + events + " size " + events.size());
        int served = 0;
        while (!events.isEmpty()) {
            Event event = events.poll();
            served++;
            System.out.println("at " + event.time + " do " + event.name);
            if (event.name.equals("guest arrives")) {
                events.offer(new Event(event.time + 1, "greet guest"));
                events.offer(new Event(event.time + 4, "guest leaves"));
            }
            if (event.name.equals("phone rings")) {
                events.offer(new Event(event.time + 2, "call back"));
            }
            if (event.name.equals("open door")) {
                events.add(new Event(event.time + 6, "lock door"));
            }
            if (served > 20) break;
        }
        System.out.println("served " + served + " remaining " + events.size() + " peek " + events.peek());

        PriorityQueue<Event> withPeek = new PriorityQueue<>(order);
        withPeek.add(new Event(2, "b"));
        withPeek.add(new Event(2, "a"));
        withPeek.add(new Event(1, "c"));
        System.out.println("peek " + withPeek.peek() + " contains? " + withPeek.contains(new Event(2, "a")));
        while (!withPeek.isEmpty()) System.out.print(withPeek.remove() + " ");
        System.out.println();
    }
}
