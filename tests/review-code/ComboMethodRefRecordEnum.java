import java.util.*;
import java.util.function.*;

public class ComboMethodRefRecordEnum {
    record Item(String name, int qty) {
        static Item create(String s) { return new Item(s, s.length()); }
    }

    enum Color {
        RED, GREEN, BLUE;
        String label() { return name().toLowerCase(); }
    }

    public static void main(String[] args) {
        Function<String, Item> mk = Item::create;
        BiFunction<String, Integer, Item> ctor = Item::new;
        Function<Item, String> getName = Item::name;
        ToIntFunction<Item> getQty = Item::qty;

        Item a = mk.apply("apple");
        Item b = ctor.apply("banana", 6);
        System.out.println(getName.apply(a) + ":" + getQty.applyAsInt(a));
        System.out.println(getName.apply(b) + ":" + getQty.applyAsInt(b));

        Function<String, Color> vo = Color::valueOf;
        Supplier<Color[]> vals = Color::values;
        Function<Color, String> lbl = Color::label;
        ToIntFunction<Color> ord = Color::ordinal;
        Function<Color, String> nm = Color::name;

        for (Color c : vals.get()) {
            System.out.println(nm.apply(c) + "=" + ord.applyAsInt(c) + ":" + lbl.apply(c));
        }
        System.out.println("vo=" + vo.apply("GREEN"));

        List<Item> items = new ArrayList<>(List.of(new Item("c", 3), new Item("a", 1), new Item("b", 2)));
        items.sort(Comparator.comparingInt(Item::qty));
        System.out.println("sorted=" + items);

        IntFunction<Item[]> arrMk = Item[]::new;
        System.out.println("arrLen=" + arrMk.apply(4).length);

        try {
            getName.apply(null);
        } catch (NullPointerException e) {
            System.out.println("npe=" + e.getMessage());
        }
    }
}
