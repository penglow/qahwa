import java.util.LinkedHashMap;
import java.util.Map;

/** A small LRU cache built by overriding `removeEldestEntry`. */
class LinkedHashMapLru {
    static class LruMap<K, V> extends LinkedHashMap<K, V> {
        final int limit;

        LruMap(int limit) {
            super(16, 0.75f, true);
            this.limit = limit;
        }

        @Override
        protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
            System.out.println("check eldest " + eldest + " size " + size());
            return size() > limit;
        }
    }

    static class RecordingMap extends LinkedHashMap<String, Integer> {
        int evicted;

        RecordingMap() {
            super(16, 0.75f, true);
        }

        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Integer> eldest) {
            if (size() > 2) {
                evicted++;
                System.out.println("evict " + eldest.getKey() + "=" + eldest.getValue());
                return true;
            }
            return false;
        }
    }

    public static void main(String[] args) {
        LruMap<String, Integer> cache = new LruMap<>(3);
        cache.put("a", 1);
        cache.put("b", 2);
        cache.put("c", 3);
        System.out.println("cache " + cache);
        cache.get("a");
        System.out.println("touched a " + cache);
        cache.put("d", 4);
        System.out.println("after d " + cache);
        cache.get("b");
        cache.put("c", 30);
        System.out.println("after c " + cache);
        cache.put("e", 5);
        System.out.println("after e " + cache);
        System.out.println("size " + cache.size() + " keys " + cache.keySet());

        RecordingMap rec = new RecordingMap();
        rec.put("x", 1);
        rec.put("y", 2);
        rec.put("z", 3);
        rec.put("w", 4);
        System.out.println("rec " + rec + " evicted " + rec.evicted);
        rec.get("y");
        rec.put("v", 5);
        System.out.println("rec after touch " + rec + " evicted " + rec.evicted);

        LruMap<String, Integer> zero = new LruMap<>(0);
        zero.put("only", 1);
        System.out.println("zero " + zero + " " + zero.size() + " " + zero.isEmpty());
        zero.put("next", 2);
        System.out.println("zero next " + zero + " " + zero.size());

        LruMap<String, Integer> big = new LruMap<>(10);
        for (int i = 1; i <= 5; i++) big.put("k" + i, i);
        System.out.println("big " + big);
        big.remove("k2");
        big.put("k6", 6);
        System.out.println("big after remove " + big);

        LinkedHashMap<String, Integer> copy = new LinkedHashMap<>(big);
        copy.put("extra", 99);
        System.out.println("copy " + copy + " big " + big);
        LinkedHashMap<String, Integer> plain = new LinkedHashMap<>(16, 0.75f, false);
        plain.put("p", 1);
        plain.put("q", 2);
        plain.put("r", 3);
        plain.get("p");
        System.out.println("not access ordered " + plain);
        plain.put("s", 4);
        System.out.println("not access ordered again " + plain);
    }
}
