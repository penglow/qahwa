import java.util.*;
import java.util.stream.*;

public class ComboStreamWithEnumRecord {
    enum Cat { FOOD, BOOK, TECH }
    record Prod(String name, Cat cat, int price) {}

    public static void main(String[] args) {
        List<Prod> ps = List.of(
            new Prod("apple", Cat.FOOD, 2),
            new Prod("java", Cat.BOOK, 40),
            new Prod("phone", Cat.TECH, 500),
            new Prod("bread", Cat.FOOD, 3),
            new Prod("laptop", Cat.TECH, 1000)
        );
        Map<Cat, Integer> byCat = ps.stream()
            .collect(Collectors.groupingBy(Prod::cat, () -> new EnumMap<>(Cat.class), Collectors.summingInt(Prod::price)));
        System.out.println("byCat=" + byCat);

        EnumSet<Cat> cats = ps.stream()
            .filter(p -> p.price() >= 10)
            .map(Prod::cat)
            .collect(Collectors.toCollection(() -> EnumSet.noneOf(Cat.class)));
        System.out.println("cats=" + cats);

        Collector<Integer, int[], Integer> custom = Collector.of(
            () -> new int[1],
            (a, x) -> a[0] += x,
            (a, b) -> { a[0] += b[0]; return a; },
            a -> a[0],
            Collector.Characteristics.UNORDERED
        );
        System.out.println("custom=" + ps.stream().map(Prod::price).collect(custom));
        System.out.println("chars=" + custom.characteristics());
        System.out.println("allChars=" + Arrays.toString(Collector.Characteristics.values()));
        System.out.println("charDecl=" + Collector.Characteristics.UNORDERED.getDeclaringClass().getName());
        System.out.println("charOrd=" + Collector.Characteristics.IDENTITY_FINISH.ordinal());
        System.out.println("charVo=" + Collector.Characteristics.valueOf("CONCURRENT"));
    }
}
