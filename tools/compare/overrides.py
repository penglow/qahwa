#!/usr/bin/env python3
"""Writes Overrides.java and OverridesMore.java: classes that extend the library's lists, maps, sets and queues and say which of their methods are called, and
what happens to `modCount`. The output of the JDK shows what a subclass can see of the library's own code."""
import pathlib, re

COLLECTION = """int size()|boolean isEmpty()|boolean contains(Object o)|Iterator<E> iterator()|Object[] toArray()|<T> T[] toArray(T[] a)
boolean add(E e)|boolean remove(Object o)|boolean containsAll(Collection<?> c)|boolean addAll(Collection<? extends E> c)
boolean removeAll(Collection<?> c)|boolean retainAll(Collection<?> c)|void clear()|String toString()""".replace("\n", "|").split("|")
LIST = """E get(int i)|E set(int i, E e)|void add(int i, E e)|E remove(int i)|int indexOf(Object o)|int lastIndexOf(Object o)|boolean addAll(int i, Collection<? extends E> c)
ListIterator<E> listIterator()|ListIterator<E> listIterator(int i)|List<E> subList(int a, int b)|boolean equals(Object o)|int hashCode()|void sort(Comparator<? super E> c)
void addFirst(E e)|void addLast(E e)|E getFirst()|E getLast()|E removeFirst()|E removeLast()""".replace("\n", "|").split("|")
QUEUE = """boolean offer(E e)|E remove()|E poll()|E element()|E peek()|boolean offerFirst(E e)|boolean offerLast(E e)|E pollFirst()|E pollLast()|E peekFirst()|E peekLast()
void push(E e)|E pop()|boolean removeFirstOccurrence(Object o)|boolean removeLastOccurrence(Object o)|Iterator<E> descendingIterator()""".replace("\n", "|").split("|")
RANGE = "protected void removeRange(int a, int b)"


def override(sign, on="super", keep="modCount"):
    """A method that says its name and passes everything on."""
    head, rest = sign.split("(", 1)
    name = head.split()[-1]
    plain = re.sub(r"<[^<>]*(<[^<>]*>[^<>]*)*>", "", rest.rstrip(")"))
    names = [p.split()[-1] for p in plain.split(", ") if p]
    call = f"{on}.{name}({', '.join(names)});"
    access = "" if head.startswith("protected") else "public "
    short = "".join(p[0] for p in plain.split(", ") if p)
    return f'    {access}{sign} {{ log("{name}{short} "); {"" if " void " in " " + head else "return "}{call} }}'


OWN = {
    "OwnList": ("AbstractList<E>", """        final Object[] in = new Object[40]; int n;
    public int size() { log("size "); return n; }
    @SuppressWarnings("unchecked") public E get(int i) { log("get" + i + " "); return (E) in[i]; }
    @SuppressWarnings("unchecked") public E set(int i, E e) { log("set" + i + " "); E old = (E) in[i]; in[i] = e; return old; }
    public void add(int i, E e) { log("add" + i + " "); for (int k = n++; k > i; k--) in[k] = in[k - 1]; in[i] = e; modCount++; }
    @SuppressWarnings("unchecked") public E remove(int i) { log("remove" + i + " "); E old = (E) in[i]; n--; for (int k = i; k < n; k++) in[k] = in[k + 1]; modCount++; return old; }""",
        [m for m in COLLECTION[1:] + LIST if m not in ("E get(int i)", "E set(int i, E e)", "void add(int i, E e)", "E remove(int i)")]),
    "OwnCollection": ("AbstractCollection<E>", """        final ArrayList<E> in = new ArrayList<>(); int modCount;
    public int size() { log("size "); return in.size(); }
    public Iterator<E> iterator() { log("iterator "); return in.iterator(); }
    public boolean add(E e) { log("add "); return in.add(e); }""",
        [m for m in COLLECTION[1:] if m not in ("Iterator<E> iterator()", "boolean add(E e)")]),
    "OwnSequence": ("AbstractSequentialList<E>", """        final LinkedList<E> in = new LinkedList<>();
    public int size() { log("size "); return in.size(); }
    public ListIterator<E> listIterator(int i) { log("listIterator" + i + " "); return in.listIterator(i); }""",
        [m for m in COLLECTION[1:] + LIST if m != "ListIterator<E> listIterator(int i)"]),
}
USES = """l.size()|l.isEmpty()|l.contains(3)|l.contains(99)|walk(l.iterator())|l.toArray().length|l.toArray(new Object[0]).length|l.toArray(new Object[9]).length|l.add(3)|l.remove((Object) 3)|l.remove((Object) 99)
l.containsAll(List.of(1, 2))|l.addAll(List.of(7, 8))|l.addAll(List.of())|l.removeAll(List.of(1, 9))|l.removeAll(List.of(50))|l.retainAll(List.of(1, 2))|l.retainAll(List.of(1, 2, 3, 4, 5))|clear(l)|l.toString()""".replace("\n", "|").split("|")
LISTS = """l.get(2)|l.set(1, 7)|add(l)|l.remove(1)|l.indexOf(3)|l.indexOf(99)|l.lastIndexOf(3)|l.lastIndexOf(99)|l.addAll(1, List.of(7, 8))|l.addAll(1, List.of())|walk(l.listIterator())|walk(l.listIterator(2))|l.subList(1, 3)|l.equals(List.of(1, 2, 3, 4, 5))|l.equals(List.of(1, 2))|l.equals(null)|l.hashCode()
sort(l, null)|sort(l, Collections.reverseOrder())|first(l)|last(l)|l.getFirst()|l.getLast()|l.removeFirst()|l.removeLast()|change(l.iterator())|edit(l.listIterator())|clear(l.subList(1, 3))|l.subList(1, 4).remove(1)|add(l.subList(1, 4))|l.subList(1, 4).addAll(List.of(6, 6))|l.subList(1, 4).indexOf(3)
l.subList(0, 4).set(1, 9)|l.subList(1, 4).subList(1, 2).get(0)|l.subList(1, 4).equals(List.of(2, 3, 4))|l.subList(1, 4).contains(4)|sort(l.subList(1, 4), Collections.reverseOrder())|l.subList(1, 4).toArray().length|l.reversed().get(1)|l.reversed().toString()|walk(l.reversed().iterator())|l.reversed().add(5)|l.reversed().remove(0)|l.reversed().indexOf(2)
sorted(l)|Collections.max(l)|Collections.min(l)|reverse(l)|swap(l)|fill(l)|Collections.frequency(l, 3)|Collections.addAll(l, 8, 9)|Collections.binarySearch(l, 4)|Collections.unmodifiableList(l).toString()|Collections.unmodifiableList(l).get(1)|new ArrayList<>(l).size()|new LinkedList<>(l).size()|List.copyOf(l).size()|loop(l)|String.valueOf(l).length()|removeAll(l)|l.removeLast()|rotate(l)|l.equals(l)""".replace("\n", "|").split("|")
QUEUES = "l.offer(4)|l.remove()|l.poll()|l.element()|l.peek()|l.offerFirst(1)|l.offerLast(2)|l.pollFirst()|l.pollLast()|l.peekFirst()|l.peekLast()|push(l)|l.pop()|l.removeFirstOccurrence(3)|l.removeLastOccurrence(3)|walk(l.descendingIterator())".split("|")
VOID = ("clear add sort first last sorted reverse swap fill rotate push".split())

out = ["import java.util.*;", "", "/** Written by tools/compare/overrides.py. */", "class Overrides {", "    static boolean on;",
       "    static void log(String s) { if (on) System.out.print(s); }"]
for name, base, more, methods in [("OwnArrayList", "ArrayList<E>", "", COLLECTION + LIST + ["void ensureCapacity(int n)", "void trimToSize()", RANGE]), ("OwnLinkedList", "LinkedList<E>", "", COLLECTION + LIST + QUEUE)] + [(n, *v) for n, v in OWN.items()]:
    out += [f"    static class {name}<E> extends {base} {{", *([more] if more else []), "        int count() { return modCount; }"]
    out += ["    " + override(m) for m in methods + ([RANGE] if name in ("OwnList", "OwnSequence", "OwnLinkedList") else [])]
    out += ["    }"]
out += """    static int walk(Iterator<?> i) { int s = 0; while (i.hasNext()) s = s * 7 + i.next().hashCode(); return s; }
    static int loop(Iterable<?> i) { int s = 0; for (Object o : i) s = s * 7 + o.hashCode(); return s; }
    static int clear(Collection<Integer> l) { l.clear(); return 0; }
    static int add(List<Integer> l) { l.add(1, 42); return 0; }
    static int first(List<Integer> l) { l.addFirst(42); return 0; }
    static int last(List<Integer> l) { l.addLast(42); return 0; }
    static int push(Deque<Integer> l) { l.push(42); return 0; }
    static int sort(List<Integer> l, Comparator<Integer> c) { l.sort(c); return 0; }
    static int sorted(List<Integer> l) { Collections.sort(l); return 0; }
    static int reverse(List<Integer> l) { Collections.reverse(l); return 0; }
    static int swap(List<Integer> l) { Collections.swap(l, 0, 3); return 0; }
    static int fill(List<Integer> l) { Collections.fill(l, 6); return 0; }
    static int rotate(List<Integer> l) { Collections.rotate(l, 2); return 0; }
    static int removeAll(List<Integer> l) { for (Iterator<Integer> i = l.iterator(); i.hasNext(); ) { i.next(); i.remove(); } return l.size(); }
    static int change(Iterator<Integer> i) { int s = 0; while (i.hasNext()) if (i.next() % 2 == 0) { i.remove(); s++; } return s; }
    static int edit(ListIterator<Integer> i) {
        while (i.hasNext()) { int x = i.next(); if (x == 2) i.add(22); if (x == 3) i.set(33); if (x == 4) i.remove(); }
        while (i.hasPrevious()) { int x = i.previous(); if (x == 22) i.remove(); if (x == 1) i.add(11); }
        return i.nextIndex();
    }""".split("\n")
number = 0
for name, uses in [("OwnArrayList", USES + LISTS + ["new ArrayList<Integer>().addAll(l)"]), ("OwnLinkedList", USES + LISTS + QUEUES), ("OwnList", USES + LISTS), ("OwnSequence", USES + LISTS), ("OwnCollection", USES)]:
    uses = [u for u in uses if not (name in ("OwnSequence", "OwnLinkedList") and "reversed" in u)]
    out += [f"    static void test{name}(int k) {{", f"        {name}<Integer> l = new {name}<>();", "        on = false;", "        for (int i = 1; i <= 5; i++) l.add(i);", "        on = true;", "        int before = l.count();",
            "        Object r = switch (k) {"]
    out += [f"            case {i} -> {u};" for i, u in enumerate(uses)]
    out += ["            default -> 0;", "        };", "        on = false;", f'        System.out.println("{name} " + k + " = " + r + " " + (l.count() - before) + " " + l);', "    }"]
    number = max(number, len(uses))
out += ["    public static void main(String[] args) {", f"        for (int k = 0; k < {number}; k++) {{",
        *[f"            {'if (k < ' + str(len(USES)) + ') ' if n == 'OwnCollection' else ''}test{n}(k);" for n in ("OwnArrayList", "OwnLinkedList", *OWN)], "        }", "    }", "}"]
(pathlib.Path(__file__).parent / "Overrides.java").write_text("\n".join(out) + "\n")

# The same for maps, sets and queues.
MAP = """int size()|boolean isEmpty()|V get(Object o)|boolean containsKey(Object o)|boolean containsValue(Object o)|V put(K k, V v)|void putAll(Map<? extends K, ? extends V> m)|V remove(Object o)|void clear()
Set<K> keySet()|Collection<V> values()|Set<Map.Entry<K, V>> entrySet()|V getOrDefault(Object o, V v)|V putIfAbsent(K k, V v)|boolean remove(Object o, Object p)|boolean replace(K k, V v, V w)|V replace(K k, V v)
V computeIfAbsent(K k, Function<? super K, ? extends V> f)|V computeIfPresent(K k, BiFunction<? super K, ? super V, ? extends V> f)|V compute(K k, BiFunction<? super K, ? super V, ? extends V> f)|V merge(K k, V v, BiFunction<? super V, ? super V, ? extends V> f)
void forEach(BiConsumer<? super K, ? super V> f)|void replaceAll(BiFunction<? super K, ? super V, ? extends V> f)|boolean equals(Object o)|int hashCode()|String toString()""".replace("\n", "|").split("|")
SEQUENCED = "Map.Entry<K, V> firstEntry()|Map.Entry<K, V> lastEntry()|Map.Entry<K, V> pollFirstEntry()|Map.Entry<K, V> pollLastEntry()".split("|")
SORTED = """K firstKey()|K lastKey()|Comparator<? super K> comparator()|Map.Entry<K, V> floorEntry(K k)|K floorKey(K k)|Map.Entry<K, V> ceilingEntry(K k)|K ceilingKey(K k)|Map.Entry<K, V> lowerEntry(K k)|K lowerKey(K k)|Map.Entry<K, V> higherEntry(K k)|K higherKey(K k)
NavigableMap<K, V> descendingMap()|NavigableSet<K> navigableKeySet()|NavigableSet<K> descendingKeySet()|NavigableMap<K, V> subMap(K k, boolean a, K l, boolean b)|NavigableMap<K, V> headMap(K k, boolean a)|NavigableMap<K, V> tailMap(K k, boolean a)|SortedMap<K, V> subMap(K k, K l)|SortedMap<K, V> headMap(K k)|SortedMap<K, V> tailMap(K k)""".replace("\n", "|").split("|")
LINKED = "boolean removeEldestEntry(Map.Entry<K, V> e)|V putFirst(K k, V v)|V putLast(K k, V v)|SequencedMap<K, V> reversed()|SequencedSet<K> sequencedKeySet()|SequencedCollection<V> sequencedValues()|SequencedSet<Map.Entry<K, V>> sequencedEntrySet()".split("|")
SETS = "boolean equals(Object o)|int hashCode()|boolean removeIf(Predicate<? super E> f)|void forEach(Consumer<? super E> f)".split("|")
TREE = """E first()|E last()|Comparator<? super E> comparator()|E floor(E e)|E ceiling(E e)|E lower(E e)|E higher(E e)|E pollFirst()|E pollLast()|NavigableSet<E> descendingSet()|Iterator<E> descendingIterator()
NavigableSet<E> subSet(E e, boolean a, E f, boolean b)|NavigableSet<E> headSet(E e, boolean a)|NavigableSet<E> tailSet(E e, boolean a)|SortedSet<E> subSet(E e, E f)|SortedSet<E> headSet(E e)|SortedSet<E> tailSet(E e)""".replace("\n", "|").split("|")
ENDS = "void addFirst(E e)|void addLast(E e)|E getFirst()|E getLast()|E removeFirst()|E removeLast()".split("|")
NO = "boolean containsAll(Collection<?> c)|boolean addAll(Collection<? extends E> c)|String toString()|boolean removeAll(Collection<?> c)|boolean retainAll(Collection<?> c)".split("|")
PLAIN = [m for m in COLLECTION if "toString" not in m] + ["String toString()"] + SETS
VECTOR = [m for m in COLLECTION + LIST if "listIterator" not in m] + SETS[2:] + "E elementAt(int i)|E firstElement()|E lastElement()|void addElement(E e)|void insertElementAt(E e, int i)|boolean removeElement(Object o)|void removeElementAt(int i)|void removeAllElements()|void setElementAt(E e, int i)|int capacity()".split("|")
MAPS = """m.size()|m.isEmpty()|m.get(3)|m.get(99)|m.containsKey(3)|m.containsValue("3")|m.put(3, "x")|m.put(9, "x")|m.putAll(Map.of(7, "7"))|m.putAll(new TreeMap<>(Map.of(7, "7", 8, "8")))|m.putAll(Map.of())|m.putAll(new HashMap<>(Map.of(1, "z")))|m.remove(3)|m.remove(99)|m.clear()|m.toString()|m.hashCode()
m.equals(Map.of(1, "1"))|m.equals(new HashMap<>(m))|new HashMap<>(m).equals(m)|m.getOrDefault(3, "d")|m.getOrDefault(99, "d")|m.putIfAbsent(3, "y")|m.putIfAbsent(99, "y")|m.remove(3, "3")|m.remove(3, "4")|m.replace(3, "3", "z")|m.replace(3, "z")|m.replace(99, "z")|m.computeIfAbsent(3, k -> "n")|m.computeIfAbsent(99, k -> "n")|m.computeIfAbsent(99, k -> null)
m.computeIfPresent(3, (k, v) -> v + k)|m.computeIfPresent(3, (k, v) -> null)|m.compute(3, (k, v) -> v + k)|m.compute(99, (k, v) -> v + k)|m.compute(3, (k, v) -> null)|m.merge(3, "a", String::concat)|m.merge(99, "a", String::concat)|m.merge(3, "a", (v, w) -> null)|m.forEach((k, v) -> log(k + v))|m.replaceAll((k, v) -> v + v)
walk(m.keySet().iterator())|walk(m.values().iterator())|walk(m.entrySet().iterator())|m.keySet().size()|m.keySet().contains(3)|m.keySet().remove(3)|m.keySet().clear()|m.keySet().toString()|m.keySet().removeAll(List.of(1, 2))|m.keySet().retainAll(List.of(1, 2))|m.keySet().equals(Set.of(1))|m.keySet().hashCode()|m.keySet().removeIf(k -> k > 3)|m.keySet().forEach(k -> log("" + k))|m.keySet().toArray().length
m.values().size()|m.values().contains("3")|m.values().remove("3")|m.values().clear()|m.values().toString()|m.values().removeIf(k -> k.equals("3"))|m.values().removeAll(List.of("1", "2"))|m.entrySet().size()|m.entrySet().contains(Map.entry(3, "3"))|m.entrySet().remove(Map.entry(3, "3"))|m.entrySet().clear()|m.entrySet().toString()|m.entrySet().iterator().next().setValue("s")|m.entrySet().equals(Set.of())|m.entrySet().hashCode()
new HashMap<>(m)|new TreeMap<>(m)|new LinkedHashMap<>(m)|new HashMap<Integer, String>().put(1, "" + m)|into(new HashMap<>(), m)|into(new TreeMap<>(), m)|Map.copyOf(m).size()|Collections.unmodifiableMap(m).toString()|Collections.unmodifiableMap(m).get(3)|new ArrayList<>(m.keySet())|new ArrayList<>(m.values())|m.entrySet().stream().count()|m.keySet().stream().map(k -> k + 1).toList()""".replace("\n", "|").split("|")
SEQUENCES = "m.firstEntry()|m.lastEntry()|m.pollFirstEntry()|m.pollLastEntry()".split("|")
SORTS = """m.firstKey()|m.lastKey()|m.floorKey(3)|m.floorEntry(0)|m.ceilingKey(4)|m.ceilingEntry(9)|m.lowerKey(3)|m.lowerEntry(1)|m.higherKey(3)|m.higherEntry(5)|m.descendingMap()|m.descendingMap().get(3)|m.descendingMap().put(9, "9")|m.navigableKeySet().first()|m.descendingKeySet()|m.descendingKeySet().pollFirst()|m.navigableKeySet().pollLast()|m.navigableKeySet().floor(3)|m.navigableKeySet().size()
m.subMap(2, 4)|m.subMap(2, 4).size()|m.subMap(2, 4).get(3)|m.subMap(2, 4).put(3, "p")|m.subMap(2, 4).remove(3)|m.subMap(2, 4).clear()|m.headMap(3).lastKey()|m.tailMap(3)|m.tailMap(3, false).firstEntry()|m.headMap(3, true).pollLastEntry()|m.subMap(2, true, 4, true).keySet()|m.subMap(2, true, 4, true).descendingMap()|m.subMap(2, 4).entrySet().size()|m.subMap(2, 4).isEmpty()|m.tailMap(3).values()|m.headMap(3).containsKey(1)|m.comparator()""".replace("\n", "|").split("|")
LINKS = """m.putFirst(3, "f")|m.putFirst(9, "f")|m.putLast(1, "l")|m.putLast(9, "l")|m.reversed().toString()|m.reversed().get(3)|m.reversed().put(9, "r")|m.reversed().remove(3)|m.reversed().firstEntry()|m.reversed().size()|m.reversed().pollFirstEntry()|m.sequencedKeySet().getFirst()|m.sequencedKeySet().removeLast()|m.sequencedValues().getLast()|m.sequencedKeySet().reversed().toString()|m.sequencedEntrySet().getFirst()|m.reversed().keySet().toString()""".split("|")
SETUSES = USES + """l.equals(Set.of(1, 2))|l.equals(new HashSet<>(l))|new HashSet<>(l).equals(l)|l.hashCode()|l.removeIf(x -> x > 3)|l.forEach(x -> log("" + x))|l.stream().map(x -> x + 1).toList()|new HashSet<>(l)|new TreeSet<>(l)|new ArrayList<>(l)|new ArrayDeque<>(l)|new PriorityQueue<>(l)|Set.copyOf(l).size()|Collections.unmodifiableCollection(l).toString()|Collections.max(l)|Collections.addAll(l, 8, 9)|change(l.iterator())|l.addAll(new TreeSet<>(Set.of(9, 10)))""".split("|")
TREES = """l.first()|l.last()|l.comparator()|l.floor(3)|l.ceiling(9)|l.lower(3)|l.higher(3)|l.pollFirst()|l.pollLast()|l.descendingSet()|l.descendingSet().first()|l.descendingSet().add(9)|walk(l.descendingIterator())|l.subSet(2, 4)|l.subSet(2, 4).size()|l.subSet(2, 4).add(3)|l.subSet(2, 4).remove(3)|l.subSet(2, 4).clear()|l.headSet(3).last()|l.tailSet(3)|l.tailSet(3, false).pollFirst()|l.subSet(2, true, 4, true).descendingSet()|l.headSet(3, true).contains(3)|new TreeSet<>((SortedSet<Integer>) l)|l.getFirst()|l.getLast()|l.removeFirst()|l.removeLast()|l.reversed().toString()""".split("|")
ENDUSES = """l.getFirst()|l.getLast()|l.removeFirst()|l.removeLast()|l.addFirst(3)|l.addFirst(9)|l.addLast(1)|l.addLast(9)|l.reversed().toString()|l.reversed().getFirst()""".split("|")
VECTORS = [u for u in LISTS if "istIterator" not in u] + """l.elementAt(2)|l.firstElement()|l.lastElement()|l.addElement(9)|l.insertElementAt(9, 1)|l.removeElement(3)|l.removeElementAt(1)|l.removeAllElements()|l.setElementAt(9, 1)|walk(l.elements().asIterator())|l.capacity()|l.removeIf(x -> x > 3)|l.forEach(x -> log("" + x))""".split("|")
STACK = "l.push(9)|l.pop()|l.peek()|l.empty()|l.search(3)".split("|")
QUEUEUSES = [u.replace("push(l)", "l.push(42)") for u in QUEUES]
KINDS = [
    ("OwnHashMap", "HashMap<K, V>", MAP, MAPS), ("OwnLinkedMap", "LinkedHashMap<K, V>", MAP + SEQUENCED + LINKED, MAPS + SEQUENCES + LINKS), ("OwnTreeMap", "TreeMap<K, V>", MAP + SEQUENCED + SORTED, MAPS + SEQUENCES + SORTS),
    ("OwnHashSet", "HashSet<E>", PLAIN, SETUSES), ("OwnLinkedSet", "LinkedHashSet<E>", PLAIN + ENDS, SETUSES + ENDUSES), ("OwnTreeSet", "TreeSet<E>", PLAIN + TREE, SETUSES + TREES),
    ("OwnDeque", "ArrayDeque<E>", [m for m in PLAIN if m not in SETS[:2]] + ENDS + QUEUE, SETUSES + ENDUSES + QUEUEUSES),
    ("OwnQueue", "PriorityQueue<E>", [m for m in PLAIN if m not in SETS[:2]] + QUEUE[:5] + ["Comparator<? super E> comparator()"], [*SETUSES, *QUEUES[:5]]),
    ("OwnVector", "Vector<E>", VECTOR, USES + VECTORS), ("OwnStack", "Stack<E>", VECTOR + "E push(E e)|E pop()|E peek()|boolean empty()|int search(Object o)".split("|"), USES + VECTORS + STACK)]
head = out[4:6]
helpers = out[out.index("    static int walk(Iterator<?> i) { int s = 0; while (i.hasNext()) s = s * 7 + i.next().hashCode(); return s; }"):]
helpers = helpers[:helpers.index("    }") + 1]
more = ["import java.util.*;", "import java.util.function.*;", "", "/** Written by tools/compare/overrides.py. */", "class OverridesMore {", *head]
for name, base, methods, _ in KINDS:
    kind = "<K, V>" if "Map" in name else "<E>"
    more += [f"    static class {name}{kind} extends {base} {{"]
    # These only ask, and the JDK asks a little more often than we do.
    for m in methods:
        if re.search(r"\b(size|iterator|toArray|comparator|forEach|keySet|values|entrySet|sequenced\w+)\(", m):
            continue
        more += ["    " + override(m)]
    more += ["    }"]
more += helpers + ["    static int into(Map<Integer, String> to, Map<Integer, String> m) { to.putAll(m); return to.size(); }"]
VOIDS = ("m.clear()", "m.putAll", "m.forEach", "m.replaceAll", "m.keySet().clear", "m.values().clear", "m.entrySet().clear", "m.keySet().forEach", "m.subMap(2, 4).clear", "l.forEach", "l.addFirst", "l.addLast", "l.push(42", "l.subSet(2, 4).clear", "l.addElement", "l.insertElementAt", "l.removeElementAt", "l.removeAllElements", "l.setElementAt")
number = 0
for name, _, _, uses in KINDS:
    if name in ("OwnDeque", "OwnQueue"):
        uses.remove("l.hashCode()")
    var, args, fill = ("m", "<Integer, String>", 'm.put(i, "" + i)') if "Map" in name else ("l", "<Integer>", "l.add(i)")
    more += [f"    static Object use{name}({name}{args} {var}, int use) {{", "        return switch (use) {"]
    more += [f"            case {i} -> " + (f"{{ {u}; yield 0; }}" if u.startswith(VOIDS) else f"{u};") for i, u in enumerate(uses)]
    more += ["            default -> 0;", "        };", "    }",
             f"    static void test{name}(int k) {{", f"        {name}{args} {var} = new {name}<>();", "        on = false;", f"        for (int i = 1; i <= 5; i++) {fill};", "        on = true;",
             "        Object r;", "        try {", f"            r = use{name}({var}, k);", '            r = r == null || r instanceof Comparator ? "" + (r == null) : r instanceof Iterable || r instanceof Map ? "" + r : r;', "        } catch (RuntimeException e) {", "            r = e;", "        }", "        on = false;",
             f'        System.out.println("{name} " + k + " = " + r + " " + {var});', "    }"]
    number = max(number, len(uses))
more += ["    public static void main(String[] args) {", f"        for (int k = 0; k < {number}; k++) {{", *[f"            if (k < {len(k[3])}) test{k[0]}(k);" for k in KINDS], "        }", "    }", "}"]
(pathlib.Path(__file__).parent / "OverridesMore.java").write_text("\n".join(more) + "\n")
