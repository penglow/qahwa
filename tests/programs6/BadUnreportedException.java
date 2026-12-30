import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class BadUnreportedException {
    static class StorageException extends Exception {
        StorageException(String message) {
            super(message);
        }
    }

    enum Bucket {
        HOT("hot"),
        WARM("warm"),
        COLD("cold");

        final String label;

        Bucket(String label) {
            this.label = label;
        }

        boolean expensive() {
            return this != COLD;
        }
    }

    record Entry(String key, String value, Bucket bucket) {
        Entry {
            if (key == null || key.isBlank()) {
                throw new IllegalArgumentException("key required");
            }
            if (value == null) {
                throw new IllegalArgumentException("value required");
            }
        }

        String render() {
            return key + "=" + value + " [" + bucket.label + "]";
        }
    }

    static class Store {
        private final Map<String, Entry> entries = new LinkedHashMap<>();

        void put(String key, String value, Bucket bucket) {
            entries.put(key, new Entry(key, value, bucket));
        }

        Entry get(String key) {
            return entries.get(key);
        }

        String summary() {
            StringBuilder sb = new StringBuilder();
            for (Entry entry : entries.values()) {
                if (sb.length() > 0) {
                    sb.append(", ");
                }
                sb.append(entry.render());
            }
            return sb.toString();
        }
    }

    static void persist(Store store, String key, String value) throws StorageException {
        if (key.isBlank()) {
            throw new StorageException("empty key");
        }
        store.put(key, value, Bucket.WARM);
    }

    static void persistAll(Store store, List<String> keys) {
        for (String key : keys) {
            persist(store, key, "value-" + key);
        }
    }

    static int totalEntries(Store store) {
        return store.summary().isEmpty() ? 0 : store.summary().split(",").length;
    }

    public static void main(String[] args) {
        Store store = new Store();
        List<String> keys = new ArrayList<>(List.of("alpha", "beta", "gamma"));
        store.put("seed", "first", Bucket.COLD);
        persistAll(store, keys);
        System.out.println("buckets: " + List.of(Bucket.values()));
        for (String key : keys) {
            Entry entry = store.get(key);
            if (entry != null) {
                System.out.println("  " + entry.render() + " expensive=" + entry.bucket().expensive());
            }
        }
        System.out.println("summary: " + store.summary());
        System.out.println("entries: " + totalEntries(store));
        try {
            persist(store, "", "bad");
        } catch (StorageException e) {
            System.out.println("caught in test: " + e.getMessage());
        }
        System.out.println("valueOf compare: " + Bucket.valueOf("HOT").compareTo(Bucket.COLD));
        System.out.println("first key present: " + (store.get("alpha") != null));
    }
}
