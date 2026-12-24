import java.util.*;

class BridgeTrace {
    static class Item implements Comparable<Item> {
        // Reached through Comparable.compareTo(Object), so through the bridge.
        public int compareTo(Item other) {
            throw new IllegalStateException("inside");
        }
    }

    static void show(Runnable action) {
        try {
            action.run();
        } catch (RuntimeException failure) {
            System.out.println(failure);
            for (StackTraceElement e : failure.getStackTrace())
                if (e.getClassName().startsWith("BridgeTrace")) System.out.println("  at " + e);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void main(String[] args) {
        Comparable raw = new Item();
        show(() -> raw.compareTo(new Item()));
        show(() -> raw.compareTo("text"));
    }
}
