import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.SortedSet;
import java.util.TreeSet;

/** The constructors and ordinary methods of `TreeSet`, and calls through `SortedSet`. */
class TreeSetBasics {
    public static void main(String[] args) {
        SortedSet<String> s = new TreeSet<>();
        s.add("pear");
        s.add("apple");
        s.add("fig");
        s.add("banana");
        s.add("apple");
        System.out.println(s + " " + s.size() + " " + s.isEmpty());
        System.out.println(s.contains("fig") + " " + s.contains("kiwi") + " " + s.remove("pear") + " " + s.remove("kiwi"));
        System.out.println("first " + s.first() + " last " + s.last() + " comparator " + (s.comparator() == null ? "natural" : "custom"));
        System.out.println("head " + s.headSet("fig") + " tail " + s.tailSet("fig") + " sub " + s.subSet("banana", "fig"));
        System.out.println(s + " " + s.containsAll(List.of("apple", "fig")) + " " + s.containsAll(List.of("apple", "melon")));
        System.out.println(s.addAll(List.of("date", "kiwi", "apple")) + " " + s);
        System.out.println(s.retainAll(List.of("apple", "fig", "kiwi")) + " " + s);
        System.out.println(s.removeAll(List.of("fig", "missing")) + " " + s);
        s.add("banana");
        System.out.println(s.removeIf(word -> word.startsWith("b")) + " " + s);

        Iterator<String> it = s.iterator();
        while (it.hasNext()) if (it.next().equals("kiwi")) it.remove();
        System.out.println("after iterator " + s);

        Object[] array = s.toArray();
        String[] typed = s.toArray(new String[0]);
        String[] wide = s.toArray(new String[5]);
        String[] made = s.toArray(String[]::new);
        System.out.println(Arrays.toString(array) + " " + Arrays.toString(typed) + " " + Arrays.toString(wide) + " " + Arrays.toString(made));

        TreeSet<String> other = new TreeSet<>(List.of("pear", "apple", "fig"));
        TreeSet<String> same = new TreeSet<>(List.of("fig", "apple", "pear"));
        System.out.println(other.equals(same) + " " + same.equals(other) + " " + other.hashCode() + " " + same.hashCode() + " " + other);
        System.out.println(other.equals(List.of("apple", "fig", "pear")) + " " + other.equals(new TreeSet<>(List.of("apple", "fig"))));

        TreeSet<String> custom = new TreeSet<>(Comparator.reverseOrder());
        custom.addAll(List.of("a", "c", "b"));
        System.out.println("custom " + custom + " " + (custom.comparator() == null ? "natural" : "custom") + " " + custom.first() + " " + custom.last());
        SortedSet<String> sorted = new TreeSet<>(Comparator.reverseOrder());
        sorted.add("x");
        sorted.add("z");
        sorted.add("y");
        TreeSet<String> fromSorted = new TreeSet<>(sorted);
        System.out.println("from sorted " + fromSorted + " " + (fromSorted.comparator() == null ? "natural" : "custom"));

        TreeSet<String> copied = new TreeSet<>(other);
        @SuppressWarnings("unchecked")
        TreeSet<String> cloned = (TreeSet<String>) copied.clone();
        cloned.add("extra");
        System.out.println("copied " + copied + " clone " + cloned + " " + copied.size() + " " + cloned.size());
        cloned.clear();
        System.out.println("cleared " + cloned + " " + cloned.isEmpty() + " " + copied);

        StringBuilder sb = new StringBuilder();
        copied.forEach(word -> sb.append(word).append(','));
        System.out.println(sb);
        Collection<String> view = copied;
        System.out.println(view + " " + view.size());
        TreeSet<String> fromCollection = new TreeSet<>(List.of("m", "a", "z", "a"));
        System.out.println("from collection " + fromCollection + " " + new ArrayList<>(fromCollection));
        SortedSet<String> ends = new TreeSet<>(List.of("x", "y", "z"));
        System.out.println("ends " + ends.getFirst() + " " + ends.getLast() + " " + ends.reversed());
        System.out.println("remove ends " + ends.removeFirst() + " " + ends.removeLast() + " " + ends);
        try { ends.addFirst("w"); } catch (UnsupportedOperationException ex) { System.out.println("addFirst refused"); }
        try { ends.addLast("w"); } catch (UnsupportedOperationException ex) { System.out.println("addLast refused"); }
    }
}
