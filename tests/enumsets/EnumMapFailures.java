import java.util.*;

@SuppressWarnings({ "unchecked", "rawtypes" })
class EnumMapFailures {
    enum Color { RED, GREEN }
    enum Other { X }

    static void show(String label, Runnable r) {
        try {
            r.run();
            System.out.println(label + ": no exception");
        } catch (RuntimeException e) {
            System.out.println(label + ": " + e.getClass().getName() + " / " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        show("null class", () -> new EnumMap((Class) null));
        show("plain class", () -> new EnumMap((Class) EnumMapFailures.class));
        show("null enummap", () -> new EnumMap((EnumMap) null));
        show("null map", () -> new EnumMap((Map) null));
        show("empty map", () -> new EnumMap(new HashMap()));
        Map<Object, Object> nullKey = new HashMap<>();
        nullKey.put(null, 1);
        show("map null key", () -> new EnumMap(nullKey));
        Map<Object, Object> stringKey = new LinkedHashMap<>();
        stringKey.put("s", 1);
        show("map string key", () -> new EnumMap(stringKey));
        Map<Object, Object> otherKey = new LinkedHashMap<>();
        otherKey.put(Other.X, 1);
        show("map other key", () -> System.out.println(new EnumMap(otherKey).getClass().getSimpleName()));

        EnumMap<Color, Integer> m = new EnumMap<>(Color.class);
        show("put null", () -> m.put(null, 1));
        show("raw put null", () -> ((Map) m).put(null, 1));
        show("raw put other", () -> ((Map) m).put(Other.X, 1));
        show("raw put string", () -> ((Map) m).put("s", 1));
        show("get null", () -> System.out.println(m.get(null)));
        show("contains null", () -> System.out.println(m.containsKey(null)));
        show("remove null", () -> System.out.println(m.remove(null)));
        show("get other", () -> System.out.println(m.get(Other.X)));
        show("contains other", () -> System.out.println(m.containsKey(Other.X)));
        show("remove other", () -> System.out.println(m.remove(Other.X)));
        show("putAll null", () -> m.putAll(null));
        Map<Object, Object> nullInMap = new LinkedHashMap<>();
        nullInMap.put(Color.RED, 1);
        nullInMap.put(null, 2);
        show("putAll null key", () -> { ((Map) m).putAll(nullInMap); System.out.println("after " + m); m.clear(); });
        Map<Object, Object> otherInMap = new LinkedHashMap<>();
        otherInMap.put(Color.RED, 1);
        otherInMap.put(Other.X, 2);
        show("putAll other", () -> { ((Map) m).putAll(otherInMap); System.out.println("after " + m); m.clear(); });
        show("putAll other first", () -> {
            Map<Object, Object> first = new LinkedHashMap<>();
            first.put(Other.X, 2);
            first.put(Color.RED, 1);
            ((Map) m).putAll(first);
            System.out.println("after " + m);
            m.clear();
        });
        m.put(Color.GREEN, null);
        m.put(Color.RED, 1);
        show("remove pair null", () -> System.out.println(m.remove(Color.GREEN, null) + " " + m));
        show("remove pair wrong", () -> System.out.println(m.remove(Color.RED, null) + " " + m));
        EnumMap copy = new EnumMap(m);
        copy.put(Color.GREEN, null);
        show("putAll copy", () -> { m.putAll(copy); System.out.println(m); });
    }
}
