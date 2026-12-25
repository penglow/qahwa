import java.util.ArrayList;
import java.util.List;

/** The common methods of `ArrayList`. */
class ArrayLists {
    public static void main(String[] args) {
        ArrayList<Integer> a = new ArrayList<>();
        for (int i = 0; i < 12; i++) a.add(i * i % 7);
        System.out.println(a + " " + a.size() + " " + a.isEmpty());
        a.add(2, 100);
        a.remove(0);
        a.remove(Integer.valueOf(100));
        System.out.println(a.remove(Integer.valueOf(55)) + " " + a.set(1, 9) + " " + a.get(1) + " " + a);
        System.out.println(a.indexOf(1) + " " + a.lastIndexOf(1) + " " + a.contains(2) + " " + a.contains("x") + " " + a.indexOf(null));
        int sum = 0;
        for (int x : a) sum += x;
        for (int i = 0; i < a.size(); i++) sum += a.get(i);
        System.out.println(sum);
        List<Integer> b = new ArrayList<>(a);
        System.out.println(b.equals(a) + " " + (b.hashCode() == a.hashCode()) + " " + b.hashCode() + " " + (a == b));
        b.addAll(a.subList(0, 3));
        b.addAll(1, List.of(7, 8));
        System.out.println(b + " " + b.removeAll(List.of(1, 2)) + " " + b + " " + b.retainAll(List.of(7, 4)) + " " + b + " " + b.containsAll(List.of(7)));
        a.addFirst(-1);
        a.addLast(-2);
        System.out.println(a.getFirst() + a.getLast() + a.removeFirst() + a.removeLast() + " " + a.reversed());
        Object[] o = a.toArray();
        Integer[] n = a.toArray(new Integer[0]);
        System.out.println(o.length + " " + n[1] + " " + o.getClass().getSimpleName() + " " + n.getClass().getSimpleName() + " " + a.toArray(new Integer[20])[a.size()]);
        a.clear();
        a.ensureCapacity(50);
        a.trimToSize();
        System.out.println(a + " " + a.isEmpty() + " " + a.addAll(b) + " " + a.addAll(new ArrayList<>()));
        ArrayList<String> s = new ArrayList<>(3);
        s.add("b"); s.add(null); s.add("a"); s.add(null);
        System.out.println(s + " " + s.indexOf(null) + " " + s.lastIndexOf(null) + " " + s.contains(null) + " " + s.remove(null) + " " + s + " " + s.hashCode());
        ArrayList<ArrayList<String>> deep = new ArrayList<>();
        for (String x : new String[] {"x", "y"}) { ArrayList<String> in = new ArrayList<>(); in.add(x); in.add(x + x); deep.add(in); }
        deep.get(0).get(1).length();
        System.out.println(deep + " " + deep.get(1).get(1).charAt(1));
        @SuppressWarnings("unchecked") ArrayList<Integer> c = (ArrayList<Integer>) a.clone();
        c.add(5);
        System.out.println(a.size() + " " + c.size());
    }
}
