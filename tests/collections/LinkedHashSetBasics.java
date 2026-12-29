import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;

/** The ordinary methods of `LinkedHashSet` and its insertion order. */
class LinkedHashSetBasics {
    public static void main(String[] args) {
        LinkedHashSet<String> s = new LinkedHashSet<>();
        System.out.println(s.isEmpty() + " " + s.size() + " " + s);
        System.out.println(s.add("pear") + " " + s.add("apple") + " " + s.add("fig") + " " + s.add("pear"));
        System.out.println(s + " " + s.size() + " " + s.contains("apple") + " " + s.contains("kiwi"));

        Iterator<String> it = s.iterator();
        while (it.hasNext()) {
            String word = it.next();
            if (word.equals("fig")) it.remove();
        }
        System.out.println("after iterator remove " + s + " " + s.size());
        System.out.println(s.remove("pear") + " " + s.remove("missing") + " " + s);

        s.add("kiwi");
        s.add("lime");
        Object[] objects = s.toArray();
        String[] strings = s.toArray(new String[0]);
        String[] wide = s.toArray(new String[5]);
        String[] made = s.toArray(String[]::new);
        System.out.println(objects.length + " " + Arrays.toString(objects));
        System.out.println(strings.length + " " + Arrays.toString(strings));
        System.out.println(wide.length + " " + Arrays.toString(wide) + " " + wide[s.size()]);
        System.out.println(made.length + " " + Arrays.toString(made));

        Collection<String> more = new ArrayList<>(List.of("apple", "melon", "kiwi"));
        System.out.println(s.containsAll(more) + " " + s.containsAll(List.of("apple", "kiwi")));
        System.out.println(s.addAll(more) + " " + s);
        System.out.println(s.retainAll(List.of("apple", "kiwi", "melon")) + " " + s);
        System.out.println(s.removeAll(List.of("melon", "missing")) + " " + s);
        System.out.println(s.removeIf(word -> word.startsWith("k")) + " " + s);

        LinkedHashSet<String> other = new LinkedHashSet<>(List.of("apple", "banana"));
        LinkedHashSet<String> same = new LinkedHashSet<>(List.of("apple", "banana"));
        System.out.println(other.equals(same) + " " + same.equals(other) + " " + other.hashCode() + " " + same.hashCode());
        System.out.println(other.equals(List.of("apple", "banana")) + " " + other.equals(new LinkedHashSet<>(List.of("banana", "apple"))) + " " + other);

        LinkedHashSet<String> sized = new LinkedHashSet<>(10);
        LinkedHashSet<String> load = new LinkedHashSet<>(10, 0.5f);
        LinkedHashSet<String> copied = new LinkedHashSet<>(List.of("z", "a", "m", "a"));
        LinkedHashSet<String> madeSet = LinkedHashSet.newLinkedHashSet(8);
        sized.add("s");
        load.add("l");
        madeSet.add("n");
        madeSet.add("m");
        System.out.println(sized + " " + load + " " + copied + " " + madeSet);

        @SuppressWarnings("unchecked")
        LinkedHashSet<String> clone = (LinkedHashSet<String>) copied.clone();
        clone.add("extra");
        System.out.println(clone + " " + copied + " " + clone.size() + " " + copied.size());
        clone.clear();
        System.out.println(clone.isEmpty() + " " + clone + " " + copied.isEmpty());

        StringBuilder sb = new StringBuilder();
        copied.forEach(word -> sb.append(word).append('|'));
        System.out.println(sb);
        System.out.println(copied.containsAll(List.of("z", "a", "m")) + " " + copied.hashCode());
    }
}
