import java.util.*;
import java.util.stream.*;

@SuppressWarnings({ "unchecked", "rawtypes" })
class EnumSetBasics {
    enum Color { RED, GREEN, BLUE }
    enum Shape { CIRCLE, SQUARE, TRIANGLE }
    enum Empty { }

    public static void main(String[] args) {
        System.out.println("empty " + EnumSet.noneOf(Color.class) + " size " + EnumSet.noneOf(Color.class).size());
        System.out.println("all " + EnumSet.allOf(Color.class) + " class " + EnumSet.allOf(Color.class).getClass().getName());
        System.out.println("all empty enum " + EnumSet.allOf(Empty.class) + " " + EnumSet.allOf(Empty.class).size());
        System.out.println("of1 " + EnumSet.of(Color.GREEN));
        System.out.println("of2 " + EnumSet.of(Color.BLUE, Color.RED));
        System.out.println("of3 " + EnumSet.of(Color.BLUE, Color.RED, Color.GREEN));
        System.out.println("of4 " + EnumSet.of(Color.BLUE, Color.RED, Color.BLUE, Color.GREEN));
        System.out.println("of5 " + EnumSet.of(Color.BLUE, Color.RED, Color.GREEN, Color.BLUE, Color.RED));
        System.out.println("ofvar " + EnumSet.of(Color.BLUE, Color.RED, Color.GREEN, Color.BLUE, Color.GREEN, Color.RED));
        System.out.println("range " + EnumSet.range(Color.RED, Color.BLUE) + " single " + EnumSet.range(Color.GREEN, Color.GREEN));
        System.out.println("complement " + EnumSet.complementOf(EnumSet.of(Color.GREEN)) + " of empty " + EnumSet.complementOf(EnumSet.noneOf(Color.class)));
        System.out.println("copyOf set " + EnumSet.copyOf(EnumSet.of(Color.BLUE, Color.RED)));
        System.out.println("copyOf list " + EnumSet.copyOf(Arrays.asList(Color.BLUE, Color.RED, Color.BLUE)));
        System.out.println("copyOf empty set " + EnumSet.copyOf(EnumSet.noneOf(Color.class)));

        EnumSet<Color> s = EnumSet.of(Color.RED);
        System.out.println("add " + s.add(Color.BLUE) + " " + s.add(Color.BLUE) + " " + s);
        System.out.println("remove " + s.remove(Color.RED) + " " + s.remove(Color.RED) + " " + s);
        System.out.println("contains " + s.contains(Color.BLUE) + " " + s.contains(null) + " " + s.contains(Shape.CIRCLE));
        System.out.println("remove foreign " + s.remove(null) + " " + s.remove(Shape.CIRCLE) + " " + s);
        s.addAll(EnumSet.of(Color.RED, Color.GREEN));
        System.out.println("addAll " + s + " size " + s.size() + " isEmpty " + s.isEmpty());
        EnumSet<Color> t = EnumSet.of(Color.RED, Color.BLUE);
        System.out.println("containsAll " + s.containsAll(t) + " " + t.containsAll(s) + " " + s.containsAll(EnumSet.noneOf(Color.class)) + " " + s.containsAll(EnumSet.of(Shape.CIRCLE)));
        System.out.println("removeAll " + s.removeAll(t) + " " + s);
        s = EnumSet.of(Color.RED, Color.GREEN, Color.BLUE);
        System.out.println("retainAll " + s.retainAll(t) + " " + s);
        System.out.println("removeAll list " + s.removeAll(Arrays.asList(Color.RED, Shape.CIRCLE)) + " " + s);
        s = EnumSet.of(Color.RED, Color.BLUE);
        System.out.println("retainAll list " + s.retainAll(Arrays.asList(Color.RED, Shape.CIRCLE)) + " " + s);
        s.addAll(Arrays.asList(Color.GREEN, Color.BLUE));
        System.out.println("addAll list " + s);
        s.clear();
        System.out.println("clear " + s + " " + s.size() + " " + s.isEmpty());
        s = EnumSet.of(Color.RED, Color.BLUE);
        System.out.println("removeIf " + s.removeIf(c -> c == Color.RED) + " " + s);
        System.out.println("toArray " + Arrays.toString(s.toArray()));
        Color[] arr = s.toArray(new Color[0]);
        System.out.println("toArray typed " + Arrays.toString(arr));
        Color[] bigger = s.toArray(new Color[4]);
        System.out.println("toArray big " + Arrays.toString(bigger));
        System.out.println("equals " + s.equals(EnumSet.of(Color.BLUE)) + " " + s.equals(EnumSet.of(Color.RED)) + " "
                + s.equals(Arrays.asList(Color.BLUE)) + " " + EnumSet.of(Color.BLUE).equals(s));
        EnumSet<Color> h1 = EnumSet.of(Color.RED, Color.BLUE);
        EnumSet<Color> h2 = EnumSet.of(Color.BLUE, Color.RED);
        System.out.println("hash " + (h1.hashCode() == h2.hashCode()) + " " + (h1.hashCode() == h1.clone().hashCode()));
        EnumSet<Color> copy = EnumSet.copyOf(h1);
        copy.add(Color.GREEN);
        System.out.println("clone independent " + h1 + " " + copy + " clone eq " + h1.clone().equals(h1));
        StringBuilder sb = new StringBuilder();
        h1.forEach(c -> sb.append(c.ordinal()));
        System.out.println("forEach " + sb);
        System.out.println("stream " + h1.stream().map(Enum::name).collect(Collectors.joining("-")) + " " + h1.parallelStream().count());

        EnumSet<Shape> other = EnumSet.of(Shape.CIRCLE, Shape.SQUARE);
        System.out.println("other ops " + other.containsAll(EnumSet.of(Color.RED)) + " " + other.removeAll(EnumSet.of(Color.RED)) + " " + other);
        System.out.println("other retain " + other.retainAll(EnumSet.of(Color.RED)) + " " + other);
        EnumSet<Shape> back = EnumSet.of(Shape.CIRCLE, Shape.SQUARE);
        try {
            ((Set) back).addAll(EnumSet.of(Color.RED));
            System.out.println("bad addAll");
        } catch (ClassCastException e) {
            System.out.println("addAll other " + e.getMessage() + " " + back);
        }
        System.out.println("addAll empty other " + ((Set) back).addAll(EnumSet.noneOf(Color.class)) + " " + back);
        System.out.println("containsAll other empty " + back.containsAll(EnumSet.noneOf(Color.class)));
        System.out.println("removeAll other " + back.removeAll(EnumSet.of(Color.RED)) + " " + back);
        System.out.println("retainAll other " + back.retainAll(EnumSet.of(Color.RED)) + " " + back);
    }
}
