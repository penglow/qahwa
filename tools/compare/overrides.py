#!/usr/bin/env python3
"""Writes Overrides.java: classes that extend the library's lists and say which of their methods are called, and
what happens to `modCount`. The output of the JDK shows what a subclass can see of the library's own code."""
import pathlib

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
    names = [p.split()[-1] for p in rest.rstrip(")").replace("Collection<? extends E>", "Collection").split(", ") if p]
    call = f"{on}.{name}({', '.join(names)});"
    access = "" if head.startswith("protected") else "public "
    short = "".join(p.split()[0][0] for p in rest.rstrip(")").split(", ") if p)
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
