// needs class literals
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Collectors;

public class EventDispatcher {
    sealed interface Event permits UserJoined, PurchaseMade, SupportTicket, Heartbeat {
    }

    record UserJoined(String user, String region) implements Event {
    }

    record PurchaseMade(String user, String item, int cents) implements Event {
        PurchaseMade {
            if (cents <= 0) {
                throw new IllegalArgumentException("purchase must cost something");
            }
        }
    }

    record SupportTicket(int id, String user, String topic, int priority) implements Event {
        SupportTicket {
            if (priority < 1 || priority > 5) {
                throw new IllegalArgumentException("priority out of range: " + priority);
            }
        }
    }

    record Heartbeat(long tick) implements Event {
    }

    static class Bus {
        private final Map<Class<?>, List<Consumer<Event>>> handlers = new LinkedHashMap<>();
        private int dispatched;

        @SuppressWarnings("unchecked")
        <E extends Event> void on(Class<E> type, Consumer<? super E> handler) {
            handlers.computeIfAbsent(type, key -> new ArrayList<>())
                    .add(event -> handler.accept((E) event));
        }

        void emit(Event event) {
            List<Consumer<Event>> list = handlers.get(event.getClass());
            int calls = 0;
            if (list != null) {
                for (Consumer<Event> handler : new ArrayList<>(list)) {
                    handler.accept(event);
                    calls++;
                }
            }
            dispatched++;
            System.out.println("[emit] " + event.getClass().getSimpleName() + " " + event + " -> " + calls + " handler(s)");
        }

        int handlerCount(Class<?> type) {
            List<Consumer<Event>> list = handlers.get(type);
            return list == null ? 0 : list.size();
        }

        String registeredNames() {
            return handlers.keySet().stream()
                    .map(Class::getSimpleName)
                    .sorted()
                    .collect(Collectors.joining(", "));
        }

        int dispatched() {
            return dispatched;
        }
    }

    static String auditLine(Event event) {
        return switch (event) {
            case UserJoined(var user, var region) -> "audit: new user " + user + " in " + region;
            case PurchaseMade(var user, var item, var cents) when cents >= 5000 ->
                    "audit: large order " + item + " by " + user + " (" + cents / 100.0 + ")";
            case PurchaseMade(var user, var item, var cents) ->
                    "audit: order " + item + " by " + user + " (" + cents / 100.0 + ")";
            case SupportTicket(var id, var user, var topic, var priority) when priority >= 4 ->
                    "audit: urgent ticket #" + id + " from " + user + " about " + topic;
            case SupportTicket(var id, var user, var topic, var priority) ->
                    "audit: ticket #" + id + " from " + user + " about " + topic;
            case Heartbeat(var tick) -> "audit: tick " + tick;
        };
    }

    static String sizeOf(Event event) {
        return switch (event) {
            case PurchaseMade p -> "order:" + p.cents();
            case SupportTicket t -> "ticket:" + t.priority();
            case UserJoined u -> "user:" + u.user();
            case Heartbeat h -> "beat:" + h.tick();
        };
    }

    public static void main(String[] args) {
        Bus bus = new Bus();
        List<String> audit = new ArrayList<>();
        Map<String, Integer> regionPoints = new LinkedHashMap<>();
        List<String> urgentTopics = new ArrayList<>();

        bus.on(Event.class, event -> {
            audit.add(auditLine(event));
            System.out.println("  [audit] " + auditLine(event));
        });
        bus.on(UserJoined.class, event -> {
            regionPoints.merge(event.region(), 10, Integer::sum);
            System.out.println("  [welcome] " + event.user() + " joined from " + event.region());
        });
        bus.on(PurchaseMade.class, event -> {
            regionPoints.merge("sales", event.cents() / 100, Integer::sum);
            System.out.println("  [billing] " + event.user() + " bought " + event.item() + " for " + event.cents());
        });
        bus.on(SupportTicket.class, event -> {
            if (event.priority() >= 4) {
                urgentTopics.add(event.topic());
            }
            System.out.println("  [support] ticket " + event.id() + " -> queue " + (event.priority() >= 4 ? "fast" : "normal"));
        });
        bus.on(Heartbeat.class, event -> System.out.println("  [health] " + sizeOf(event)));

        System.out.println("event class: " + Event.class.getSimpleName() + " / " + Event.class.getName());
        System.out.println("types: " + UserJoined.class.getSimpleName() + ", " + PurchaseMade.class.getSimpleName()
                + ", " + SupportTicket.class.getSimpleName() + ", " + Heartbeat.class.getSimpleName());
        System.out.println("registered: " + bus.registeredNames());

        List<Event> events = List.of(
                new UserJoined("mira", "north"),
                new UserJoined("tavi", "south"),
                new PurchaseMade("mira", "kettle", 4599),
                new PurchaseMade("tavi", "filter", 1299),
                new SupportTicket(7, "jules", "login", 4),
                new SupportTicket(8, "noor", "invoice", 2),
                new Heartbeat(1),
                new PurchaseMade("noor", "mug set", 7200),
                new UserJoined("jules", "north"),
                new Heartbeat(2));
        for (Event event : events) {
            bus.emit(event);
        }
        try {
            events.add(new SupportTicket(9, "x", "bad", 3));
        } catch (UnsupportedOperationException e) {
            System.out.println("fixed event list cannot change");
        }
        try {
            bus.emit(new PurchaseMade("x", "free", 0));
        } catch (IllegalArgumentException e) {
            System.out.println("rejected purchase: " + e.getMessage());
        }

        System.out.println();
        System.out.println("audit trail (" + audit.size() + " entries):");
        for (int i = 0; i < audit.size(); i++) {
            System.out.printf("  %2d. %s%n", i + 1, audit.get(i));
        }
        System.out.println("handlers: Event=" + bus.handlerCount(Event.class)
                + " UserJoined=" + bus.handlerCount(UserJoined.class)
                + " PurchaseMade=" + bus.handlerCount(PurchaseMade.class)
                + " SupportTicket=" + bus.handlerCount(SupportTicket.class)
                + " Heartbeat=" + bus.handlerCount(Heartbeat.class));
        System.out.println("dispatched total: " + bus.dispatched());
        System.out.println("region points: " + regionPoints);
        System.out.println("urgent topics: " + urgentTopics);
        List<String> sortedRegions = new ArrayList<>(regionPoints.keySet());
        sortedRegions.sort(Comparator.naturalOrder());
        System.out.println("regions sorted: " + sortedRegions);
        Map<String, Integer> sortedPoints = regionPoints.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, Integer::sum, LinkedHashMap::new));
        System.out.println("sorted points: " + sortedPoints);
        System.out.println("class checks: " + (new Heartbeat(9).getClass() == Heartbeat.class)
                + " " + (new UserJoined("a", "b") instanceof Event));
    }
}
