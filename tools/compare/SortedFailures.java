import java.util.*;

/** What sorted maps and sets refuse, and keys, values and comparators that fail inside them: the lines of the JDK in
 * the traces count, too. The argument is the number of the case. */
class SortedFailures {
    static boolean boom;

    static class Cmp implements Comparator<Integer> {
        public int compare(Integer a, Integer b) {
            if (boom) throw new IllegalStateException("cmp");
            return Integer.compare(a, b);
        }
    }

    static class BadKey implements Comparable<BadKey> {
        final int v;
        BadKey(int v) { this.v = v; }
        public int compareTo(BadKey o) {
            if (boom) throw new IllegalStateException("cto");
            return Integer.compare(v, o.v);
        }
    }

    static TreeMap<Integer, Integer> map() {
        TreeMap<Integer, Integer> m = new TreeMap<>();
        m.put(10, 10);
        m.put(20, 20);
        m.put(30, 30);
        return m;
    }

    static void fail(Object a) { throw new IllegalStateException("on " + a); }

    static void go(int n) {
        switch (n) {
            case 0 -> new TreeMap<Integer, Integer>().put(null, 1);
            case 1 -> { TreeMap<Integer, Integer> m = map(); m.put(null, 1); }
            case 2 -> new TreeMap<Object, Integer>().put(new Object(), 1);
            case 3 -> { TreeMap<Object, Integer> m = new TreeMap<>(); m.put("a", 1); m.put(new Object(), 1); }
            case 4 -> new TreeMap<Integer, Integer>().get(null);
            case 5 -> map().get(null);
            case 6 -> new TreeMap<Object, Integer>().get(new Object());
            case 7 -> { TreeMap<Object, Integer> m = new TreeMap<>(); m.put("a", 1); m.get(new Object()); }
            case 8 -> { TreeMap<Object, Integer> m = new TreeMap<>(); m.put(1, 1); m.get("one"); }
            case 9 -> { var m = new TreeMap<Integer, Integer>(new Cmp()); boom = true; m.put(1, 1); }
            case 10 -> { var m = new TreeMap<Integer, Integer>(new Cmp()); boom = false; m.put(1, 1); boom = true; m.put(2, 2); }
            case 11 -> { boom = true; new TreeMap<BadKey, Integer>().put(new BadKey(1), 1); }
            case 12 -> { boom = false; var m = new TreeMap<BadKey, Integer>(); m.put(new BadKey(1), 1); boom = true; m.put(new BadKey(2), 2); }
            case 13 -> { var m = new TreeMap<Integer, Integer>(new Cmp()); boom = false; m.put(1, 1); boom = true; m.get(1); }
            case 14 -> { boom = false; var m = new TreeMap<BadKey, Integer>(); m.put(new BadKey(1), 1); boom = true; m.get(new BadKey(1)); }
            case 15 -> new TreeMap<Integer, Integer>().firstKey();
            case 16 -> new TreeMap<Integer, Integer>().lastKey();
            case 17 -> new TreeSet<Integer>().first();
            case 18 -> new TreeSet<Integer>().last();
            case 19 -> new TreeSet<Integer>().getFirst();
            case 20 -> new TreeSet<Integer>().getLast();
            case 21 -> new TreeSet<Integer>().removeFirst();
            case 22 -> new TreeSet<Integer>().removeLast();
            case 23 -> { TreeMap<Integer, Integer> m = map(); for (Integer k : m.keySet()) m.put(k + 1, 1); }
            case 24 -> { TreeMap<Integer, Integer> m = map(); for (Integer v : m.values()) m.put(40, 1); }
            case 25 -> { TreeMap<Integer, Integer> m = map(); for (Map.Entry<Integer, Integer> e : m.entrySet()) m.put(40, 1); }
            case 26 -> { TreeSet<Integer> s = new TreeSet<>(List.of(1, 2, 3)); for (Integer k : s) s.add(9); }
            case 27 -> { TreeMap<Integer, Integer> m = map(); ((NavigableMap<Integer, Integer>) m.subMap(10, true, 30, false)).put(5, 1); }
            case 28 -> { TreeMap<Integer, Integer> m = map(); ((NavigableMap<Integer, Integer>) m.subMap(10, true, 30, false)).put(40, 1); }
            case 29 -> { TreeMap<Integer, Integer> m = map(); m.firstEntry().setValue(1); }
            case 30 -> { TreeMap<Integer, Integer> m = map(); m.floorEntry(15).setValue(1); }
            case 31 -> { TreeMap<Integer, Integer> m = map(); m.pollFirstEntry().setValue(1); }
            case 32 -> { TreeMap<Integer, Integer> m = map(); m.pollLastEntry().setValue(1); }
            case 33 -> map().subMap(30, 10);
            case 34 -> { TreeMap<Integer, Integer> m = map(); ((NavigableMap<Integer, Integer>) m.subMap(10, 30)).subMap(5, 20); }
            case 35 -> { TreeMap<Integer, Integer> m = map(); m.subMap(10, 30).headMap(40); }
            case 36 -> { TreeMap<Integer, Integer> m = map(); m.subMap(10, 30).tailMap(5); }
            case 37 -> { TreeMap<Integer, Integer> m = map(); m.headMap(20).headMap(30); }
            case 38 -> { TreeMap<Integer, Integer> m = map(); m.tailMap(20).tailMap(10); }
            case 39 -> { TreeMap<Integer, Integer> m = map(); m.headMap(20).tailMap(20); }
            case 40 -> { TreeMap<Integer, Integer> m = map(); m.tailMap(20).headMap(20); }
            case 41 -> { TreeMap<Integer, Integer> m = map(); ((NavigableMap<Integer, Integer>) m.subMap(10, 30)).putIfAbsent(5, 1); }
            case 42 -> { TreeMap<Integer, Integer> m = map(); ((NavigableMap<Integer, Integer>) m.subMap(10, 30)).computeIfAbsent(5, k -> 1); }
            case 43 -> { TreeMap<Integer, Integer> m = map(); ((NavigableMap<Integer, Integer>) m.subMap(10, 30)).compute(5, (k, v) -> 1); }
            case 44 -> { TreeMap<Integer, Integer> m = map(); ((NavigableMap<Integer, Integer>) m.subMap(10, 30)).merge(5, 1, (a, b) -> a); }
            case 45 -> new TreeMap<Integer, Integer>().computeIfAbsent(1, null);
            case 46 -> new TreeMap<Integer, Integer>().compute(1, null);
            case 47 -> new TreeMap<Integer, Integer>().merge(1, null, (a, b) -> a);
            case 48 -> new TreeMap<Integer, Integer>().merge(1, 1, null);
            case 49 -> map().putAll(null);
            case 50 -> { TreeMap<Integer, Integer> m = map(); m.keySet().add(40); }
            case 51 -> { TreeMap<Integer, Integer> m = map(); m.keySet().addAll(List.of(40)); }
            case 52 -> { TreeMap<Integer, Integer> m = map(); m.entrySet().add(new AbstractMap.SimpleEntry<>(40, 40)); }
            case 53 -> { TreeMap<Integer, Integer> m = map(); m.values().add(40); }
            case 54 -> { TreeMap<Integer, Integer> m = map(); m.keySet().iterator().remove(); }
            case 55 -> { TreeMap<Integer, Integer> m = map(); Iterator<Integer> it = m.keySet().iterator(); it.next(); it.remove(); it.remove(); }
            case 56 -> { TreeMap<Integer, Integer> m = map(); Iterator<Integer> it = m.keySet().iterator(); while (it.hasNext()) it.next(); it.next(); }
            case 57 -> new TreeMap<Integer, Integer>().entrySet().iterator().next();
            case 58 -> new TreeSet<Integer>().iterator().next();
            case 59 -> new TreeSet<Integer>().iterator().remove();
            case 60 -> { TreeSet<Integer> s = new TreeSet<>(List.of(1)); Iterator<Integer> it = s.iterator(); it.next(); s.add(2); it.remove(); }
            case 61 -> { TreeSet<Integer> s = new TreeSet<>(List.of(1)); s.iterator().next(); s.add(2); s.iterator().next(); }
            case 62 -> Collections.unmodifiableMap(map()).put(1, 1);
            case 63 -> Collections.unmodifiableSortedMap(map()).put(1, 1);
            case 64 -> Collections.unmodifiableSortedMap(map()).remove(10);
            case 65 -> Collections.unmodifiableSortedMap(map()).clear();
            case 66 -> Collections.unmodifiableSortedMap(map()).pollFirstEntry();
            case 67 -> map().subMap(10, 20).headMap(5);
            case 68 -> Collections.unmodifiableNavigableMap(map()).put(1, 1);
            case 69 -> Collections.unmodifiableNavigableMap(map()).pollFirstEntry();
            case 70 -> Collections.unmodifiableNavigableMap(map()).pollLastEntry();
            case 71 -> Collections.unmodifiableNavigableMap(map()).descendingMap().put(1, 1);
            case 72 -> Collections.unmodifiableNavigableMap(map()).headMap(20, true).clear();
            case 73 -> Collections.unmodifiableSortedSet(new TreeSet<>(List.of(1))).add(2);
            case 74 -> Collections.unmodifiableSortedSet(new TreeSet<>(List.of(1))).remove(1);
            case 75 -> Collections.unmodifiableSortedSet(new TreeSet<>(List.of(1))).clear();
            case 76 -> Collections.unmodifiableSortedSet(new TreeSet<>(List.of(1))).headSet(5).add(2);
            case 77 -> Collections.unmodifiableNavigableSet(new TreeSet<>(List.of(1))).pollFirst();
            case 78 -> Collections.unmodifiableNavigableSet(new TreeSet<>(List.of(1))).pollLast();
            case 79 -> Collections.unmodifiableNavigableSet(new TreeSet<>(List.of(1))).addFirst(2);
            case 80 -> Collections.unmodifiableNavigableSet(new TreeSet<>(List.of(1))).removeFirst();
            case 81 -> Collections.emptySortedMap().put(1, 1);
            case 82 -> Collections.emptySortedMap().firstKey();
            case 83 -> Collections.emptySortedMap().lastKey();
            case 84 -> Collections.emptyNavigableMap().pollFirstEntry();
            case 85 -> Collections.emptyNavigableMap().put(1, 1);
            case 86 -> Collections.emptyNavigableMap().firstKey();
            case 87 -> Collections.emptyNavigableSet().pollFirst();
            case 88 -> Collections.emptyNavigableSet().add(1);
            case 89 -> Collections.emptyNavigableSet().first();
            case 90 -> Collections.emptySortedSet().first();
            case 91 -> Collections.emptySortedSet().add(1);
            case 92 -> new TreeMap<Integer, Integer>().descendingMap().firstKey();
            case 93 -> map().descendingMap().subMap(10, 30);
            case 94 -> { TreeMap<Integer, Integer> m = map(); m.replaceAll((k, v) -> { if (k == 20) m.put(40, 1); return v; }); }
            case 95 -> { TreeMap<Integer, Integer> m = map(); m.forEach((k, v) -> { if (k == 20) m.put(40, 1); }); }
            case 96 -> { TreeMap<Integer, Integer> m = map(); m.computeIfPresent(10, (k, v) -> { m.put(40, 1); return v; }); }
            case 97 -> { TreeMap<Integer, Integer> m = map(); m.compute(10, (k, v) -> { m.put(40, 1); return v; }); }
            case 98 -> { TreeMap<Integer, Integer> m = map(); m.merge(10, 1, (a, b) -> { m.put(40, 1); return a; }); }
            case 99 -> { TreeMap<Integer, Integer> m = map(); m.subMap(10, 30).keySet().iterator().next(); }
            case 100 -> { TreeMap<Integer, Integer> m = map(); m.descendingMap().entrySet().iterator().next(); }
            case 101 -> new AbstractMap.SimpleImmutableEntry<>(1, 1).setValue(2);
            case 102 -> new TreeSet<Integer>(List.of(1, 2)).subSet(2, 1);
            case 103 -> new TreeSet<Integer>(List.of(1, 2)).headSet(1).tailSet(2);
            case 104 -> new TreeSet<Integer>(List.of(1, 2)).tailSet(2).headSet(1);
            case 105 -> new TreeMap<Integer, Integer>().subMap(5, 3);
            case 106 -> new TreeMap<Integer, Integer>().tailMap(1).subMap(5, 3);
            case 107 -> new TreeMap<Integer, Integer>().headMap(5).subMap(1, 10);
        }
    }


    public static void main(String[] args) {
        boom = false;
        go(Integer.parseInt(args[0]));
    }
}
