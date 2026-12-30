import java.util.*;

/** clone() of collections and of classes below them keeps the class and its own fields. */
class CloneKinds {
    static class L<E> extends ArrayList<E> { int tag = 1; List<E> seen = new ArrayList<>(); public boolean add(E e) { seen.add(e); return super.add(e); } }
    static class K<E> extends LinkedList<E> { int adds; public boolean add(E e) { adds++; return super.add(e); } }
    static class M<A, B> extends HashMap<A, B> { int puts; public B put(A a, B b) { puts++; return super.put(a, b); } }
    static class N<A, B> extends LinkedHashMap<A, B> { int max = 2; protected boolean removeEldestEntry(Map.Entry<A, B> e) { return size() > max; } }
    static class S<E> extends HashSet<E> { String name = "s"; }
    static class R<E> extends LinkedHashSet<E> { String name = "r"; }
    static class T<A, B> extends TreeMap<A, B> { T() { super((Comparator<? super A>) Comparator.reverseOrder()); } int n = 7; }
    static class U<E> extends TreeSet<E> { int n = 8; }
    static class V<E> extends Vector<E> { int n = 9; }
    static class W<E> extends Stack<E> { int n = 10; }
    static class D<E> extends ArrayDeque<E> { int n = 11; }
    enum E { A, B, C }
    static class X extends EnumMap<E, String> { int n = 12; X() { super(E.class); } }
    static class Both extends ArrayList<String> implements Cloneable { public Both clone() { Both b = (Both) super.clone(); b.add("in clone"); return b; } }

    static void show(Object a, Object b) {
        System.out.println(a.getClass().getName() + " " + b.getClass().getName() + " " + (a != b) + a.equals(b) + " " + a + " " + b);
    }

    public static void main(String[] args) {
        L<String> l = new L<>(); l.add("x"); l.add("y"); l.tag = 5;
        L<String> l2 = (L<String>) l.clone(); l2.add("z"); show(l, l2); System.out.println(l2.tag + " " + (l.seen == l2.seen) + l.seen);
        K<String> k = new K<>(); k.add("a"); k.add("b"); k.addFirst("0"); K<String> k2 = (K<String>) k.clone(); k2.removeLast(); show(k, k2); System.out.println(k.adds + " " + k2.adds);
        M<String, Integer> m = new M<>(); for (int i = 0; i < 20; i++) m.put("k" + i, i); Set<String> ks = m.keySet(); m.values(); m.entrySet();
        M<String, Integer> m2 = (M<String, Integer>) m.clone(); m2.remove("k3"); show(m, m2); System.out.println(m.puts + " " + m2.puts + " " + ks.size() + m2.keySet().size() + m2.values().size() + m2.entrySet().size());
        N<String, Integer> n = new N<>(); n.put("1", 1); n.put("2", 2); n.put("3", 3); n.keySet(); N<String, Integer> n2 = (N<String, Integer>) n.clone(); n2.put("4", 4); n2.max = 3; n2.put("5", 5); show(n, n2); System.out.println(n2.keySet() + " " + n2.reversed());
        LinkedHashMap<String, Integer> acc = new LinkedHashMap<>(4, 0.5f, true); acc.put("a", 1); acc.put("b", 2); acc.get("a");
        LinkedHashMap<String, Integer> acc2 = (LinkedHashMap<String, Integer>) acc.clone(); acc2.get("b"); acc2.put("c", 3); acc2.get("a"); show(acc, acc2);
        S<Integer> s = new S<>(); s.add(4); s.name = "q"; S<Integer> s2 = (S<Integer>) s.clone(); s2.add(5); show(s, s2); System.out.println(s2.name);
        R<Integer> r = new R<>(); r.add(9); r.add(4); R<Integer> r2 = (R<Integer>) r.clone(); r2.remove(9); r2.addFirst(1); show(r, r2);
        T<String, Integer> t = new T<>(); t.put("a", 1); t.put("c", 3); t.keySet(); t.descendingMap(); t.values(); T<String, Integer> t2 = (T<String, Integer>) t.clone(); t2.put("b", 2); show(t, t2); System.out.println(t2.n + " " + t2.keySet() + t2.descendingMap() + t2.values() + t2.navigableKeySet() + t.keySet());
        U<Integer> u = new U<>(); u.add(3); u.add(1); U<Integer> u2 = (U<Integer>) u.clone(); u2.add(2); show(u, u2); show(u2.headSet(3), ((TreeSet<Integer>) u2.headSet(3)).clone());
        V<Integer> v = new V<>(); v.add(3); V<Integer> v2 = (V<Integer>) v.clone(); v2.add(2); show(v, v2); System.out.println(v2.capacity() + " " + v.capacity());
        W<Integer> w = new W<>(); w.push(3); W<Integer> w2 = (W<Integer>) w.clone(); w2.push(2); show(w, w2); System.out.println(w2.pop() + " " + w2.n);
        D<Integer> d = new D<>(); for (int i = 0; i < 9; i++) d.addFirst(i); d.pollLast(); D<Integer> d2 = (D<Integer>) d.clone(); d2.add(2); System.out.println(d + " " + d2 + d2.n);
        X x = new X(); x.put(E.B, "b"); x.keySet(); X x2 = (X) x.clone(); x2.put(E.A, null); show(x, x2); System.out.println(x2.keySet() + " " + x.keySet() + x2.n);
        Both b = new Both(); b.add("one"); show(b, b.clone());
        ArrayList<Object> e = new ArrayList<>(); ArrayList<Object> e2 = (ArrayList<Object>) e.clone(); e2.add(1); show(e, e2);
        Object anon = new ArrayList<Integer>(List.of(1, 2)) { int k = args.length; public String toString() { return "anon" + k + size(); } }.clone(); System.out.println(anon + " " + anon.getClass().getName());
        Iterator<Integer> it = u2.iterator(); it.next(); u2.clone(); System.out.println(it.next());
        TreeSet<Integer> big = new TreeSet<>(); for (int i = 0; i < 100; i++) big.add(i * 7 % 101); TreeSet<Integer> big2 = (TreeSet<Integer>) big.clone(); for (int i = 0; i < 101; i += 2) big2.remove(i); System.out.println(big.size() + " " + big2);
    }
}
