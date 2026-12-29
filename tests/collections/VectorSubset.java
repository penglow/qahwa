import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Vector;

/** The listed methods of `Vector`, exercised through a plain `Vector` and a `Stack`. */
class VectorSubset {
    static void caught(String what, Runnable action) {
        try {
            action.run();
            System.out.println(what + " ok");
        } catch (RuntimeException ex) {
            System.out.println(what + " " + ex.getClass().getSimpleName());
        }
    }

    public static void main(String[] args) {
        Vector<String> v = new Vector<>();
        System.out.println(v.isEmpty() + " " + v.size() + " " + v + " " + v.toString());
        System.out.println("add " + v.add("b") + " " + v.add("d") + " " + v);
        v.add(1, "c");
        v.add(0, "a");
        v.addElement("e");
        System.out.println("added " + v + " size " + v.size());
        System.out.println("get " + v.get(0) + " " + v.get(4) + " elementAt " + v.elementAt(2));
        System.out.println("first " + v.firstElement() + " last " + v.lastElement());
        System.out.println("indexOf c " + v.indexOf("c") + " indexOf z " + v.indexOf("z") + " indexOf c from 3 " + v.indexOf("c", 3));
        System.out.println("contains a " + v.contains("a") + " contains z " + v.contains("z") + " isEmpty " + v.isEmpty());

        System.out.println("set " + v.set(2, "C") + " " + v);
        v.setElementAt("D", 3);
        v.insertElementAt("bb", 2);
        System.out.println("after sets and insert " + v);
        System.out.println("remove index " + v.remove(0) + " " + v);
        System.out.println("remove object " + v.remove("z") + " " + v.remove("bb") + " " + v);
        v.removeElementAt(1);
        System.out.println("after removeElementAt " + v);

        Iterator<String> it = v.iterator();
        StringBuilder seen = new StringBuilder();
        while (it.hasNext()) {
            String item = it.next();
            seen.append(item).append(' ');
            if (item.equals("D")) it.remove();
        }
        System.out.println("iterator " + seen + "now " + v);
        StringBuilder each = new StringBuilder();
        for (String item : v) each.append(item).append(',');
        System.out.println("foreach " + each);

        Vector<String> same = new Vector<>();
        same.add("b");
        same.add("e");
        System.out.println("equals " + v.equals(same) + " " + same.equals(v) + " " + v.equals(List.of("b", "e")) + " " + v);
        same.add("extra");
        System.out.println("after add " + same + " equals " + v.equals(same));

        Vector<Integer> numbers = new Vector<>();
        numbers.add(10);
        numbers.add(20);
        numbers.add(30);
        System.out.println("numbers " + numbers + " get " + numbers.get(1) + " " + numbers.elementAt(2) + " size " + numbers.size());
        numbers.set(1, 25);
        numbers.setElementAt(35, 2);
        numbers.insertElementAt(5, 0);
        System.out.println("numbers changed " + numbers + " indexOf 25 " + numbers.indexOf(25));
        numbers.addElement(40);
        System.out.println("after addElement " + numbers + " last " + numbers.lastElement());
        numbers.remove(0);
        numbers.remove(Integer.valueOf(40));
        numbers.removeElementAt(0);
        System.out.println("after removes " + numbers + " first " + numbers.firstElement());
        numbers.removeAllElements();
        System.out.println("removed all " + numbers + " " + numbers.isEmpty() + " " + numbers.size());

        Vector<String> empty = new Vector<>();
        caught("first empty", () -> empty.firstElement());
        caught("last empty", () -> empty.lastElement());
        caught("get empty", () -> empty.get(0));
        caught("elementAt empty", () -> empty.elementAt(0));
        caught("remove index empty", () -> empty.remove(0));
        caught("removeElementAt empty", () -> empty.removeElementAt(0));
        caught("set empty", () -> empty.set(0, "x"));
        caught("setElementAt empty", () -> empty.setElementAt("x", 0));
        caught("insert empty", () -> empty.insertElementAt("x", 1));
        caught("indexOf null", () -> System.out.println(empty.indexOf(null) + " " + empty.contains(null)));

        Vector<String> full = new Vector<>();
        full.add("x");
        full.add("y");
        caught("removeElementAt bad", () -> full.removeElementAt(5));
        caught("insertElementAt bad", () -> full.insertElementAt("z", 5));
        caught("setElementAt bad", () -> full.setElementAt("z", 5));
        caught("set bad", () -> full.set(5, "z"));
        caught("remove bad", () -> full.remove(5));
        System.out.println("full still " + full);
        System.out.println("clear " + full.size() + " " + full);
        full.clear();
        System.out.println("after clear " + full + " " + full.isEmpty() + " " + full.size());
        try {
            for (String item : full) {
                full.add("boom");
            }
        } catch (ConcurrentModificationException ex) {
            System.out.println("changed in loop " + ex.getClass().getSimpleName());
        }
        caught("empty last after clear", () -> full.lastElement());
        try {
            System.out.println(full.firstElement());
        } catch (NoSuchElementException ex) {
            System.out.println("first after clear " + ex.getClass().getSimpleName());
        }
    }
}
