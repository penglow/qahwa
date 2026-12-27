import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

/** The basic methods of `Set` on a `HashSet`. */
class SetBasics {
    public static void main(String[] args) {
        Set<String> s = new HashSet<>();
        System.out.println(s.isEmpty() + " " + s.size() + " " + s + " " + s.add("a") + " " + s.add("b") + " " + s.add("a") + " " + s);
        System.out.println(s.remove("a") + " " + s.remove("zz") + " " + s + " " + s.contains("b") + " " + s.contains("a"));
        System.out.println(s.add(null) + " " + s.add(null) + " " + s.contains(null) + " " + s.size() + " " + s.remove(null) + " " + s.remove(null) + " " + s.contains(null));
        s.add("x");
        s.add("y");
        s.add("z");
        System.out.println(s);

        Set<String> a = new HashSet<>(List.of("a", "b", "c"));
        Set<String> b = new HashSet<>(List.of("c", "d", "e", "f", "g"));
        Set<String> u = new HashSet<>(a);
        System.out.println(u.addAll(b) + " " + u + " " + new HashSet<>(a).addAll(a));
        Set<String> inter = new HashSet<>(a);
        System.out.println(inter.retainAll(b) + " " + inter + " " + new HashSet<>(a).retainAll(b));
        Set<String> small = new HashSet<>(List.of("a", "b"));
        System.out.println(small.retainAll(b) + " " + small + " " + small.retainAll(b));
        Set<String> diff = new HashSet<>(a);
        System.out.println(diff.removeAll(b) + " " + diff + " " + diff.removeAll(b));
        Set<String> c = new HashSet<>(b);
        System.out.println(c.removeAll(a) + " " + c);
        Set<String> listArg = new HashSet<>(a);
        System.out.println(listArg.addAll(List.of("q", "q", "r", "a")) + " " + listArg);
        System.out.println(listArg.retainAll(List.of("q", "r", "zz", "q")) + " " + listArg);
        System.out.println(listArg.removeAll(List.of("q", "not")) + " " + listArg);
        Set<String> same = new HashSet<>(a);
        System.out.println(same.addAll(same) + " " + same + " " + same.retainAll(same) + " " + same + " " + same.removeAll(same) + " " + same);

        Set<String> x = new HashSet<>(List.of("a", "b", "c"));
        Set<String> y = new HashSet<>(List.of("c", "b", "a"));
        System.out.println(x.equals(y) + " " + (x.hashCode() == y.hashCode()) + " " + x.hashCode() + " " + x.equals(List.of("a", "b", "c")) + " " + x.equals(null) + " " + x);
        System.out.println(x.containsAll(List.of("a", "c")) + " " + x.containsAll(List.of("a", "z")) + " " + x.containsAll(List.of()) + " " + x.contains("zz") + " " + x.contains(1));
        Set<String> dup = new HashSet<>(List.of("b", "a", "b", "c", "a", "b"));
        System.out.println(dup + " " + dup.size() + " " + dup.contains("b"));
        Set<String> fromSet = new HashSet<>(x);
        @SuppressWarnings("unchecked")
        Set<String> cloned = (Set<String>) ((HashSet<String>) fromSet).clone();
        cloned.add("new");
        cloned.remove("a");
        System.out.println(fromSet + " " + cloned + " " + fromSet.equals(cloned));
        HashSet<String> empty = new HashSet<>();
        System.out.println(empty + " " + empty.hashCode() + " " + empty.equals(new HashSet<>()));
        x.clear();
        System.out.println(x + " " + x.isEmpty() + " " + x.size());
        Object[] arr = dup.toArray();
        String[] sarr = dup.toArray(new String[0]);
        System.out.println(arr.length + " " + arr[0] + " " + sarr.length + " " + sarr[0]);

        Set<String> iter = new HashSet<>(List.of("p", "q", "r", "s"));
        Iterator<String> it = iter.iterator();
        while (it.hasNext()) {
            String v = it.next();
            if (v.equals("q") || v.equals("s")) it.remove();
        }
        StringBuilder fe = new StringBuilder();
        iter.forEach(v -> fe.append(v));
        System.out.println(iter + " " + fe + " " + iter.removeIf(v -> v.equals("p")) + " " + iter + " " + iter.size());
        Set<String> copySet = new HashSet<>(iter);
        System.out.println(copySet.addAll(iter) + " " + copySet + " " + copySet.containsAll(iter));
    }
}
