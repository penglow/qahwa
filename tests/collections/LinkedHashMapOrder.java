import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SequencedCollection;
import java.util.SequencedMap;

/** Access order and the sequenced view methods of `LinkedHashMap`. */
class LinkedHashMapOrder {
    public static void main(String[] args) {
        LinkedHashMap<String, Integer> m = new LinkedHashMap<>(16, 0.75f, true);
        m.put("a", 1);
        m.put("b", 2);
        m.put("c", 3);
        System.out.println(m);
        m.get("a");
        System.out.println("after get a " + m);
        m.put("b", 20);
        System.out.println("after put b " + m);
        m.get("missing");
        System.out.println("after get missing " + m);
        m.put("a", 10);
        System.out.println("after put a " + m);
        m.putIfAbsent("c", 99);
        System.out.println("after putIfAbsent c " + m);
        m.computeIfPresent("b", (k, v) -> v + 1);
        System.out.println("after computeIfPresent b " + m);
        m.compute("c", (k, v) -> v + 1);
        System.out.println("after compute c " + m);
        System.out.println("first " + m.firstEntry() + " last " + m.lastEntry());

        m.putFirst("a", 5);
        System.out.println("putFirst a " + m);
        m.putLast("c", 7);
        System.out.println("putLast c " + m);
        m.putFirst("new", 0);
        System.out.println("putFirst new " + m);
        m.putLast("end", 9);
        System.out.println("putLast end " + m);

        LinkedHashMap<String, Integer> poll = new LinkedHashMap<>(16, 0.75f, true);
        poll.put("p", 1);
        poll.put("q", 2);
        poll.put("r", 3);
        System.out.println(poll.pollFirstEntry() + " " + poll);
        System.out.println(poll.pollLastEntry() + " " + poll);
        System.out.println(poll.pollFirstEntry() + " " + poll.pollFirstEntry() + " " + poll.pollLastEntry() + " " + poll);
        System.out.println(poll.firstEntry() + " " + poll.lastEntry());

        LinkedHashMap<String, Integer> plain = new LinkedHashMap<>();
        plain.put("one", 1);
        plain.put("two", 2);
        plain.put("three", 3);
        SequencedMap<String, Integer> seq = plain;
        System.out.println(seq.firstEntry() + " " + seq.lastEntry());
        System.out.println(seq.sequencedKeySet() + " " + seq.sequencedValues() + " " + seq.sequencedEntrySet());
        System.out.println(seq.reversed());

        SequencedMap<String, Integer> rev = plain.reversed();
        rev.put("zero", 0);
        System.out.println("plain after reversed put " + plain);
        rev.remove("three");
        System.out.println("plain after reversed remove " + plain);
        System.out.println("rev " + rev + " first " + rev.firstEntry() + " last " + rev.lastEntry());
        System.out.println(rev.pollFirstEntry() + " " + plain);
        rev.putFirst("front", -1);
        rev.putLast("back", 99);
        System.out.println("after reversed ends " + plain);

        List<String> keys = new ArrayList<>(plain.sequencedKeySet());
        List<Integer> values = new ArrayList<>(plain.sequencedValues());
        List<String> entries = new ArrayList<>();
        for (Map.Entry<String, Integer> e : plain.sequencedEntrySet()) entries.add(e.getKey() + "=" + e.getValue());
        System.out.println(keys + " " + values + " " + entries);

        SequencedCollection<Integer> vals = plain.sequencedValues();
        try { vals.addFirst(-5); } catch (UnsupportedOperationException ex) { System.out.println("values addFirst refused"); }
        try { vals.addLast(100); } catch (UnsupportedOperationException ex) { System.out.println("values addLast refused"); }
        System.out.println("reversed values " + vals.reversed());
        vals.removeFirst();
        vals.removeLast();
        System.out.println("after value ends " + plain);

        LinkedHashMap<String, Integer> ins = new LinkedHashMap<>(16, 0.75f);
        ins.put("x", 1);
        ins.put("y", 2);
        ins.get("x");
        System.out.println("insertion order " + ins + " " + ins.firstEntry() + " " + ins.lastEntry());
    }
}
