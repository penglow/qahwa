import java.util.*;

class UncaughtEnumMapPutNull {
    enum Color { RED, GREEN }

    public static void main(String[] args) {
        EnumMap<Color, Integer> map = new EnumMap<>(Color.class);
        map.put(Color.RED, 1);
        System.out.println("before " + map);
        map.put(null, 2);
        System.out.println("after " + map);
    }
}
