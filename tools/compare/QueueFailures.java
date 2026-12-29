import java.util.*;
import java.util.function.*;

// Calls of deques, priority queues, vectors and stacks that fail.
@SuppressWarnings({"unchecked", "rawtypes"})
public class QueueFailures {
    static class Bad {
        public boolean equals(Object o) { return Z.boom(); }
        public String toString() { return Z.boom(); }
    }
    static class Cx implements Comparator<Integer> {
        public int compare(Integer a, Integer b) { return Z.boom(); }
    }
    static class Z {
        static <T> T boom() { int z = 0; z /= z; return null; }
    }
    static ArrayDeque<String> emptyDeque() { return new ArrayDeque<>(); }
    static PriorityQueue<Integer> emptyQueue() { return new PriorityQueue<>(); }
    static Vector<String> vector() { return new Vector<>(List.of("a", "b", "c")); }
    static Stack<String> stack() { Stack<String> s = new Stack<>(); s.push("a"); s.push("b"); s.push("c"); return s; }

    public static void main(String[] a) {
        int i = Integer.parseInt(a[0]);
        if (i / 100 == 0) {
            switch (i) {
                case 0 -> c0(); case 1 -> c1(); case 2 -> c2(); case 3 -> c3(); case 4 -> c4(); case 5 -> c5(); case 6 -> c6(); case 7 -> c7(); case 8 -> c8(); case 9 -> c9();
                case 10 -> c10(); case 11 -> c11(); case 12 -> c12(); case 13 -> c13(); case 14 -> c14(); case 15 -> c15(); case 16 -> c16(); case 17 -> c17(); case 18 -> c18(); case 19 -> c19();
                case 20 -> c20(); case 21 -> c21(); case 22 -> c22(); case 23 -> c23(); case 24 -> c24(); case 25 -> c25(); case 26 -> c26(); case 27 -> c27(); case 28 -> c28(); case 29 -> c29();
                case 30 -> c30(); case 31 -> c31(); case 32 -> c32(); case 33 -> c33(); case 34 -> c34(); case 35 -> c35(); case 36 -> c36(); case 37 -> c37(); case 38 -> c38(); case 39 -> c39();
                case 40 -> c40(); case 41 -> c41(); case 42 -> c42(); case 43 -> c43(); case 44 -> c44(); case 45 -> c45(); case 46 -> c46(); case 47 -> c47(); case 48 -> c48(); case 49 -> c49();
                case 50 -> c50(); case 51 -> c51(); case 52 -> c52(); case 53 -> c53(); case 54 -> c54(); case 55 -> c55(); case 56 -> c56(); case 57 -> c57(); case 58 -> c58(); case 59 -> c59();
                case 60 -> c60(); case 61 -> c61(); case 62 -> c62(); case 63 -> c63(); case 64 -> c64(); case 65 -> c65(); case 66 -> c66(); case 67 -> c67(); case 68 -> c68(); case 69 -> c69();
                case 70 -> c70(); case 71 -> c71(); case 72 -> c72(); case 73 -> c73(); case 74 -> c74(); case 75 -> c75(); case 76 -> c76(); case 77 -> c77(); case 78 -> c78();
                default -> { }
            }
        }
    }

    static Object c0() { return emptyDeque().removeFirst(); }
    static Object c1() { return emptyDeque().removeLast(); }
    static Object c2() { return emptyDeque().getFirst(); }
    static Object c3() { return emptyDeque().getLast(); }
    static Object c4() { return emptyDeque().pop(); }
    static Object c5() { return emptyDeque().remove(); }
    static Object c6() { return emptyDeque().element(); }
    static Object c7() { ArrayDeque<String> d = emptyDeque(); d.add(null); return d; }
    static Object c8() { ArrayDeque<String> d = emptyDeque(); d.offer(null); return d; }
    static Object c9() { ArrayDeque<String> d = emptyDeque(); d.addFirst(null); return d; }
    static Object c10() { ArrayDeque<String> d = emptyDeque(); d.addLast(null); return d; }
    static Object c11() { ArrayDeque<String> d = emptyDeque(); d.offerFirst(null); return d; }
    static Object c12() { ArrayDeque<String> d = emptyDeque(); d.offerLast(null); return d; }
    static Object c13() { ArrayDeque<String> d = emptyDeque(); d.push(null); return d; }
    static Object c14() { ArrayDeque<String> d = emptyDeque(); return d.removeIf(null); }
    static Object c15() { ArrayDeque<String> d = emptyDeque(); return d.removeAll(null); }
    static Object c16() { ArrayDeque<String> d = emptyDeque(); return d.retainAll(null); }
    static Object c17() { ArrayDeque<String> d = emptyDeque(); d.forEach(null); return d; }
    static Object c18() { ArrayDeque<String> d = emptyDeque(); d.addAll(List.of("a", null)); return d; }
    static Object c19() { return new ArrayDeque<Object>(List.of("a", new Object())); }
    static Object c20() { return emptyQueue().remove(); }
    static Object c21() { return emptyQueue().element(); }
    static Object c22() { PriorityQueue<Integer> q = emptyQueue(); q.add(null); return q; }
    static Object c23() { PriorityQueue<Integer> q = emptyQueue(); q.offer(null); return q; }
    static Object c24() { PriorityQueue<Object> q = new PriorityQueue<>(); q.add("a"); q.add(new Object()); return q; }
    static Object c25() { PriorityQueue<Object> q = new PriorityQueue<>(); q.add(new Object()); q.add("a"); return q; }
    static Object c26() { return new PriorityQueue<Object>(List.of("a", new Object())); }
    static Object c27() { return new PriorityQueue<Object>(List.of(new Object(), "a")); }
    static Object c28() { PriorityQueue<Integer> q = new PriorityQueue<>(new Cx()); q.addAll(List.of(1, 2, 3)); return q.poll(); }
    static Object c29() { PriorityQueue<Integer> q = new PriorityQueue<>(new Cx()); q.addAll(List.of(1, 2, 3)); return q.remove(2); }
    static Object c30() { PriorityQueue<Integer> q = new PriorityQueue<>(new Cx()); q.addAll(List.of(1, 2, 3)); return q.removeIf(x -> true); }
    static Object c31() { PriorityQueue<Integer> q = emptyQueue(); return q.removeIf(null); }
    static Object c32() { PriorityQueue<Integer> q = emptyQueue(); return q.removeAll(null); }
    static Object c33() { PriorityQueue<Integer> q = emptyQueue(); return q.retainAll(null); }
    static Object c34() { PriorityQueue<Integer> q = emptyQueue(); q.forEach(null); return q; }
    static Object c35() { PriorityQueue<Integer> q = new PriorityQueue<>(); return q.iterator().next(); }
    static Object c36() { PriorityQueue<Integer> q = new PriorityQueue<>(); q.iterator().remove(); return q; }
    static Object c37() { PriorityQueue<Integer> q = new PriorityQueue<>(List.of(1, 2, 3)); for (int x : q) q.add(4); return q; }
    static Object c38() { PriorityQueue<Object> q = new PriorityQueue<>(List.of(1, 2)); q.add(new Bad()); return q; }
    static Object c39() { PriorityQueue<Object> q = new PriorityQueue<>(); q.add(new Bad()); q.add(new Bad()); q.remove(new Bad()); return q; }
    static Object c40() { Vector<String> v = new Vector<>(); return v.get(0); }
    static Object c41() { return vector().get(5); }
    static Object c42() { return vector().get(-1); }
    static Object c43() { return vector().elementAt(5); }
    static Object c44() { Vector<String> v = new Vector<>(); return v.elementAt(0); }
    static Object c45() { Vector<String> v = new Vector<>(); return v.elementAt(-1); }
    static Object c46() { Vector<String> v = new Vector<>(); return v.firstElement(); }
    static Object c47() { Vector<String> v = new Vector<>(); return v.lastElement(); }
    static Object c48() { Vector<String> v = new Vector<>(); return v.remove(0); }
    static Object c49() { return vector().remove(5); }
    static Object c50() { return vector().remove(-1); }
    static Object c51() { Vector<String> v = new Vector<>(); v.removeElementAt(0); return v; }
    static Object c52() { Vector<String> v = vector(); v.removeElementAt(5); return v; }
    static Object c53() { Vector<String> v = vector(); v.removeElementAt(-1); return v; }
    static Object c54() { Vector<String> v = new Vector<>(); return v.set(0, "x"); }
    static Object c55() { Vector<String> v = vector(); return v.set(5, "x"); }
    static Object c56() { return vector().set(-1, "x"); }
    static Object c57() { Vector<String> v = new Vector<>(); v.setElementAt("x", 0); return v; }
    static Object c58() { Vector<String> v = vector(); v.setElementAt("x", 5); return v; }
    static Object c59() { Vector<String> v = vector(); v.setElementAt("x", -1); return v; }
    static Object c60() { Vector<String> v = vector(); v.insertElementAt("x", 5); return v; }
    static Object c61() { Vector<String> v = new Vector<>(); v.insertElementAt("x", 1); return v; }
    static Object c62() { Vector<String> v = vector(); v.insertElementAt("x", -1); return v; }
    static Object c63() { Vector<String> v = vector(); v.add(5, "x"); return v; }
    static Object c64() { Vector<Integer> v = new Vector<>(List.of(1, 2, 1)); return v.indexOf(1, -1); }
    static Object c65() { Vector<Integer> v = new Vector<>(List.of(1, 2, 1)); return v.lastIndexOf(1, 5); }
    static Object c66() { return new Vector<>().iterator().next(); }
    static Object c67() { Vector<String> v = vector(); v.iterator().remove(); return v; }
    static Object c68() { Vector<String> v = vector(); Iterator<String> it = v.iterator(); v.add("x"); return it.next(); }
    static Object c69() { Vector<String> v = vector(); for (String x : v) v.add("x"); return v; }
    static Object c70() { return new Stack<String>().pop(); }
    static Object c71() { return new Stack<String>().peek(); }
    static Object c72() { return stack().get(5); }
    static Object c73() { Stack<String> s = stack(); for (String x : s) s.push("x"); return s; }
    static Object c74() { Vector<String> v = vector(); Iterator<String> it = v.iterator(); it.next(); v.add("x"); it.remove(); return v; }
    static Object c75() { vector().forEach(null); return 0; }
    static Object c76() { Stack<String> s = stack(); Iterator<String> it = s.iterator(); it.next(); it.next(); it.next(); return it.next(); }
    static Object c77() { PriorityQueue<Integer> q = new PriorityQueue<>(List.of(1, 2, 3)); Iterator<Integer> it = q.iterator(); q.add(4); return it.next(); }
    static Object c78() { ArrayDeque<String> d = new ArrayDeque<>(List.of("a")); Iterator<String> it = d.iterator(); it.next(); return it.next(); }
}
