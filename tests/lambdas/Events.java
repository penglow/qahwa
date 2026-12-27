import java.util.*;
import java.util.function.*;

/** A small event bus with a list of consumers. */
class Events {
    static class Bus {
        private final List<Consumer<String>> handlers = new ArrayList<>();
        private final List<String> seen = new ArrayList<>();
        int on(Consumer<String> handler) {
            handlers.add(handler);
            return handlers.size() - 1;
        }
        void off(int index) {
            handlers.remove(index);
        }
        void emit(String event) {
            seen.add(event);
            for (Consumer<String> h : handlers) h.accept(event);
        }
        int count() { return handlers.size(); }
        List<String> log() { return seen; }
    }

    public static void main(String[] args) {
        Bus bus = new Bus();
        StringBuilder log = new StringBuilder();
        List<String> errors = new ArrayList<>();
        int[] counts = {0, 0};
        bus.on(e -> {
            log.append("L:").append(e).append(" ");
            counts[0]++;
        });
        bus.on(e -> {
            if (e.startsWith("error")) errors.add(e);
        });
        Consumer<String> upper = e -> System.out.println("upper " + e.toUpperCase());
        Consumer<String> stamp = e -> System.out.println("stamp [" + e + "]");
        int combined = bus.on(upper.andThen(stamp));
        bus.on(e -> counts[1] += e.length());
        bus.on(e -> System.out.println("all " + e));
        bus.emit("start");
        bus.emit("error one");
        bus.emit("tick");
        System.out.println("log " + log);
        System.out.println("errors " + errors + " counts " + counts[0] + " " + counts[1]);
        bus.off(combined);
        bus.emit("after off");
        System.out.println("log " + log + " handlers " + bus.count());
        boolean[] fired = {false};
        bus.on(e -> {
            if (!fired[0]) {
                fired[0] = true;
                System.out.println("once " + e);
            }
        });
        bus.emit("a");
        bus.emit("b");
        System.out.println("handlers " + bus.count() + " seen " + bus.log());

        Bus ordered = new Bus();
        ordered.on(e -> System.out.print("1" + e + " "));
        ordered.on(e -> System.out.print("2" + e + " "));
        ordered.emit("x");
        ordered.emit("y");
        System.out.println();

        List<Integer> lengths = new ArrayList<>();
        Bus collect = new Bus();
        collect.on(e -> lengths.add(e.length()));
        collect.on(e -> System.out.print("collecting " + e + "; "));
        collect.emit("one");
        collect.emit("three");
        System.out.println("lengths " + lengths + " count " + collect.count());
    }
}
