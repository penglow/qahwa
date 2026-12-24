import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** About the size and style of a student answer: classes, generics, collections, a lambda, a stream. */
public class Words {
    interface Shape {
        double area();
    }

    record Circle(double r) implements Shape {
        public double area() {
            return Math.PI * r * r;
        }
    }

    record Square(double side) implements Shape {
        public double area() {
            return side * side;
        }
    }

    static <T extends Comparable<T>> T max(List<T> items) {
        T best = items.get(0);
        for (T item : items) {
            if (item.compareTo(best) > 0) {
                best = item;
            }
        }
        return best;
    }

    static Map<String, Integer> count(String text) {
        Map<String, Integer> counts = new HashMap<>();
        for (String word : text.split(" ")) {
            counts.merge(word, 1, Integer::sum);
        }
        return counts;
    }

    public static void main(String[] args) {
        Map<String, Integer> counts = count("a b a c b a");
        List<String> keys = new ArrayList<>(counts.keySet());
        keys.sort(Comparator.comparing((String k) -> counts.get(k)).reversed());
        System.out.println(keys);
        System.out.println(max(List.of(3, 9, 4)));
        List<Shape> shapes = List.of(new Circle(1), new Square(2));
        System.out.println(shapes.stream().map(Shape::area).map(a -> a > 3.5).collect(Collectors.toList()));
    }
}
