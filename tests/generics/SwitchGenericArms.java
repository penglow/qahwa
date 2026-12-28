import java.util.*;

// A switch expression of a basic type whose arms are values of a generic class.
public class SwitchGenericArms {
    static class Box<T> { T t; Box(T t) { this.t = t; } T get() { return t; } }
    static <T> T id(T t) { return t; }
    public static void main(String[] args) {
        Map<String, Integer> m = new HashMap<>(); m.put("a", 7);
        List<Double> l = List.of(1.5, 2.5);
        Box<Boolean> b = new Box<>(true); Box<Character> c = new Box<>('c'); Box<Long> g = new Box<>(9L);
        for (int k = 0; k < 4; k++) {
            System.out.println("n: " + switch (k) { case 0 -> m.getOrDefault("b", 5); case 1 -> m.get("a"); case 2 -> id(2); default -> 0; });
            int s = 1 + switch (k) { case 0 -> m.get("a"); case 1 -> { yield id(3); } case 2 -> 'x'; default -> 0; };
            double d = switch (k) { case 0 -> l.get(0); case 1 -> 1; case 2 -> g.t; default -> id(2f); } * 2;
            var x = switch (k) { case 0 -> l.get(1); default -> 1; };
            boolean n = !switch (k) { case 0 -> b.t; case 1 -> b.get(); default -> false; };
            long w = 1; w += switch (k) { case 0 -> g.get(); case 1 -> c.t; default -> 1; };
            boolean e = switch (k) { case 0 -> c.get(); default -> 'd'; } == 'c';
            int o = switch (k) { case 0: yield m.get("a"); default: yield 1; } % 4;
            if (switch (k) { case 0 -> b.t; default -> false; }) System.out.print("if ");
            Object q = switch (k) { case 0 -> m.get("a"); case 1 -> 2; default -> 3.5; };
            System.out.println(s + " " + d + " " + x + " " + n + " " + w + " " + e + " " + o + " " + q);
            switch (k) { case 0 -> m.get("a"); default -> id(1); }
        }
        try { System.out.println(1 + switch (args.length) { case 0 -> m.get("z"); default -> 1; }); }
        catch (NullPointerException e) { System.out.println(e.getMessage()); }
        List raw = new ArrayList(); raw.add("s"); List<Integer> bad = raw;
        try { System.out.println(1 + switch (args.length) { case 0 -> bad.get(0); default -> 1; }); }
        catch (ClassCastException e) { System.out.println("cast"); }
    }
}
