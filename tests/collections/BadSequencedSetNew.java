import java.util.LinkedHashSet;
import java.util.SequencedSet;

/** The `SequencedSet` interface cannot be created with `new`. */
class BadSequencedSetNew {
    public static void main(String[] args) {
        LinkedHashSet<String> concrete = new LinkedHashSet<>();
        concrete.add("one");
        concrete.add("two");
        concrete.add("three");
        concrete.addFirst("zero");
        concrete.addLast("four");
        System.out.println(concrete + " " + concrete.size());
        System.out.println("first " + concrete.getFirst() + " last " + concrete.getLast());
        System.out.println("reversed " + concrete.reversed());
        System.out.println("contains " + concrete.contains("two") + " missing " + concrete.contains("five"));
        System.out.println("remove " + concrete.remove("three") + " " + concrete);
        System.out.println("removeFirst " + concrete.removeFirst() + " " + concrete);
        System.out.println("removeLast " + concrete.removeLast() + " " + concrete);
        SequencedSet<String> good = concrete;
        System.out.println("good " + good + " " + good.getFirst() + " " + good.getLast());
        good.add("five");
        System.out.println("after add " + good);
        System.out.println("reversed " + good.reversed());
        System.out.println("removeFirst " + good.removeFirst() + " " + good);
        System.out.println("removeLast " + good.removeLast() + " " + good);
        System.out.println("size " + good.size() + " empty " + good.isEmpty());
        good.addAll(java.util.List.of("a", "b"));
        System.out.println("added " + good);
        System.out.println("containsAll " + good.containsAll(java.util.List.of("a", "b")));
        System.out.println("removeIf " + good.removeIf(word -> word.equals("a")) + " " + good);
        System.out.println("toString " + good.toString());
        good.clear();
        System.out.println("cleared " + good + " " + good.isEmpty());
        SequencedSet<String> bad = new SequencedSet<>();
        System.out.println(bad);
    }
}
