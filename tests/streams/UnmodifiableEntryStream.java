import java.util.*;
public class UnmodifiableEntryStream {
    public static void main(String[] args) {
        Map<String, Integer> m = Collections.unmodifiableMap(new HashMap<>(Map.of("a", 1)));
        try { m.entrySet().stream().forEach(e -> e.setValue(9)); } catch (UnsupportedOperationException e) { System.out.println(e); }
        System.out.println(m);
    }
}
