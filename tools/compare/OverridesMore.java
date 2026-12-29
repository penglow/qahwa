import java.util.*;
import java.util.function.*;

/** Written by tools/compare/overrides.py. */
class OverridesMore {
    static boolean on;
    static void log(String s) { if (on) System.out.print(s); }
    static class OwnHashMap<K, V> extends HashMap<K, V> {
        public boolean isEmpty() { log("isEmpty "); return super.isEmpty(); }
        public V get(Object o) { log("getO "); return super.get(o); }
        public boolean containsKey(Object o) { log("containsKeyO "); return super.containsKey(o); }
        public boolean containsValue(Object o) { log("containsValueO "); return super.containsValue(o); }
        public V put(K k, V v) { log("putKV "); return super.put(k, v); }
        public void putAll(Map<? extends K, ? extends V> m) { log("putAllM "); super.putAll(m); }
        public V remove(Object o) { log("removeO "); return super.remove(o); }
        public void clear() { log("clear "); super.clear(); }
        public V getOrDefault(Object o, V v) { log("getOrDefaultOV "); return super.getOrDefault(o, v); }
        public V putIfAbsent(K k, V v) { log("putIfAbsentKV "); return super.putIfAbsent(k, v); }
        public boolean remove(Object o, Object p) { log("removeOO "); return super.remove(o, p); }
        public boolean replace(K k, V v, V w) { log("replaceKVV "); return super.replace(k, v, w); }
        public V replace(K k, V v) { log("replaceKV "); return super.replace(k, v); }
        public V computeIfAbsent(K k, Function<? super K, ? extends V> f) { log("computeIfAbsentKF "); return super.computeIfAbsent(k, f); }
        public V computeIfPresent(K k, BiFunction<? super K, ? super V, ? extends V> f) { log("computeIfPresentKB "); return super.computeIfPresent(k, f); }
        public V compute(K k, BiFunction<? super K, ? super V, ? extends V> f) { log("computeKB "); return super.compute(k, f); }
        public V merge(K k, V v, BiFunction<? super V, ? super V, ? extends V> f) { log("mergeKVB "); return super.merge(k, v, f); }
        public void replaceAll(BiFunction<? super K, ? super V, ? extends V> f) { log("replaceAllB "); super.replaceAll(f); }
        public boolean equals(Object o) { log("equalsO "); return super.equals(o); }
        public int hashCode() { log("hashCode "); return super.hashCode(); }
        public String toString() { log("toString "); return super.toString(); }
    }
    static class OwnLinkedMap<K, V> extends LinkedHashMap<K, V> {
        public boolean isEmpty() { log("isEmpty "); return super.isEmpty(); }
        public V get(Object o) { log("getO "); return super.get(o); }
        public boolean containsKey(Object o) { log("containsKeyO "); return super.containsKey(o); }
        public boolean containsValue(Object o) { log("containsValueO "); return super.containsValue(o); }
        public V put(K k, V v) { log("putKV "); return super.put(k, v); }
        public void putAll(Map<? extends K, ? extends V> m) { log("putAllM "); super.putAll(m); }
        public V remove(Object o) { log("removeO "); return super.remove(o); }
        public void clear() { log("clear "); super.clear(); }
        public V getOrDefault(Object o, V v) { log("getOrDefaultOV "); return super.getOrDefault(o, v); }
        public V putIfAbsent(K k, V v) { log("putIfAbsentKV "); return super.putIfAbsent(k, v); }
        public boolean remove(Object o, Object p) { log("removeOO "); return super.remove(o, p); }
        public boolean replace(K k, V v, V w) { log("replaceKVV "); return super.replace(k, v, w); }
        public V replace(K k, V v) { log("replaceKV "); return super.replace(k, v); }
        public V computeIfAbsent(K k, Function<? super K, ? extends V> f) { log("computeIfAbsentKF "); return super.computeIfAbsent(k, f); }
        public V computeIfPresent(K k, BiFunction<? super K, ? super V, ? extends V> f) { log("computeIfPresentKB "); return super.computeIfPresent(k, f); }
        public V compute(K k, BiFunction<? super K, ? super V, ? extends V> f) { log("computeKB "); return super.compute(k, f); }
        public V merge(K k, V v, BiFunction<? super V, ? super V, ? extends V> f) { log("mergeKVB "); return super.merge(k, v, f); }
        public void replaceAll(BiFunction<? super K, ? super V, ? extends V> f) { log("replaceAllB "); super.replaceAll(f); }
        public boolean equals(Object o) { log("equalsO "); return super.equals(o); }
        public int hashCode() { log("hashCode "); return super.hashCode(); }
        public String toString() { log("toString "); return super.toString(); }
        public Map.Entry<K, V> firstEntry() { log("firstEntry "); return super.firstEntry(); }
        public Map.Entry<K, V> lastEntry() { log("lastEntry "); return super.lastEntry(); }
        public Map.Entry<K, V> pollFirstEntry() { log("pollFirstEntry "); return super.pollFirstEntry(); }
        public Map.Entry<K, V> pollLastEntry() { log("pollLastEntry "); return super.pollLastEntry(); }
        public boolean removeEldestEntry(Map.Entry<K, V> e) { log("removeEldestEntryM "); return super.removeEldestEntry(e); }
        public V putFirst(K k, V v) { log("putFirstKV "); return super.putFirst(k, v); }
        public V putLast(K k, V v) { log("putLastKV "); return super.putLast(k, v); }
        public SequencedMap<K, V> reversed() { log("reversed "); return super.reversed(); }
    }
    static class OwnTreeMap<K, V> extends TreeMap<K, V> {
        public boolean isEmpty() { log("isEmpty "); return super.isEmpty(); }
        public V get(Object o) { log("getO "); return super.get(o); }
        public boolean containsKey(Object o) { log("containsKeyO "); return super.containsKey(o); }
        public boolean containsValue(Object o) { log("containsValueO "); return super.containsValue(o); }
        public V put(K k, V v) { log("putKV "); return super.put(k, v); }
        public void putAll(Map<? extends K, ? extends V> m) { log("putAllM "); super.putAll(m); }
        public V remove(Object o) { log("removeO "); return super.remove(o); }
        public void clear() { log("clear "); super.clear(); }
        public V getOrDefault(Object o, V v) { log("getOrDefaultOV "); return super.getOrDefault(o, v); }
        public V putIfAbsent(K k, V v) { log("putIfAbsentKV "); return super.putIfAbsent(k, v); }
        public boolean remove(Object o, Object p) { log("removeOO "); return super.remove(o, p); }
        public boolean replace(K k, V v, V w) { log("replaceKVV "); return super.replace(k, v, w); }
        public V replace(K k, V v) { log("replaceKV "); return super.replace(k, v); }
        public V computeIfAbsent(K k, Function<? super K, ? extends V> f) { log("computeIfAbsentKF "); return super.computeIfAbsent(k, f); }
        public V computeIfPresent(K k, BiFunction<? super K, ? super V, ? extends V> f) { log("computeIfPresentKB "); return super.computeIfPresent(k, f); }
        public V compute(K k, BiFunction<? super K, ? super V, ? extends V> f) { log("computeKB "); return super.compute(k, f); }
        public V merge(K k, V v, BiFunction<? super V, ? super V, ? extends V> f) { log("mergeKVB "); return super.merge(k, v, f); }
        public void replaceAll(BiFunction<? super K, ? super V, ? extends V> f) { log("replaceAllB "); super.replaceAll(f); }
        public boolean equals(Object o) { log("equalsO "); return super.equals(o); }
        public int hashCode() { log("hashCode "); return super.hashCode(); }
        public String toString() { log("toString "); return super.toString(); }
        public Map.Entry<K, V> firstEntry() { log("firstEntry "); return super.firstEntry(); }
        public Map.Entry<K, V> lastEntry() { log("lastEntry "); return super.lastEntry(); }
        public Map.Entry<K, V> pollFirstEntry() { log("pollFirstEntry "); return super.pollFirstEntry(); }
        public Map.Entry<K, V> pollLastEntry() { log("pollLastEntry "); return super.pollLastEntry(); }
        public K firstKey() { log("firstKey "); return super.firstKey(); }
        public K lastKey() { log("lastKey "); return super.lastKey(); }
        public Map.Entry<K, V> floorEntry(K k) { log("floorEntryK "); return super.floorEntry(k); }
        public K floorKey(K k) { log("floorKeyK "); return super.floorKey(k); }
        public Map.Entry<K, V> ceilingEntry(K k) { log("ceilingEntryK "); return super.ceilingEntry(k); }
        public K ceilingKey(K k) { log("ceilingKeyK "); return super.ceilingKey(k); }
        public Map.Entry<K, V> lowerEntry(K k) { log("lowerEntryK "); return super.lowerEntry(k); }
        public K lowerKey(K k) { log("lowerKeyK "); return super.lowerKey(k); }
        public Map.Entry<K, V> higherEntry(K k) { log("higherEntryK "); return super.higherEntry(k); }
        public K higherKey(K k) { log("higherKeyK "); return super.higherKey(k); }
        public NavigableMap<K, V> descendingMap() { log("descendingMap "); return super.descendingMap(); }
        public NavigableSet<K> navigableKeySet() { log("navigableKeySet "); return super.navigableKeySet(); }
        public NavigableSet<K> descendingKeySet() { log("descendingKeySet "); return super.descendingKeySet(); }
        public NavigableMap<K, V> subMap(K k, boolean a, K l, boolean b) { log("subMapKbKb "); return super.subMap(k, a, l, b); }
        public NavigableMap<K, V> headMap(K k, boolean a) { log("headMapKb "); return super.headMap(k, a); }
        public NavigableMap<K, V> tailMap(K k, boolean a) { log("tailMapKb "); return super.tailMap(k, a); }
        public SortedMap<K, V> subMap(K k, K l) { log("subMapKK "); return super.subMap(k, l); }
        public SortedMap<K, V> headMap(K k) { log("headMapK "); return super.headMap(k); }
        public SortedMap<K, V> tailMap(K k) { log("tailMapK "); return super.tailMap(k); }
    }
    static class OwnHashSet<E> extends HashSet<E> {
        public boolean isEmpty() { log("isEmpty "); return super.isEmpty(); }
        public boolean contains(Object o) { log("containsO "); return super.contains(o); }
        public boolean add(E e) { log("addE "); return super.add(e); }
        public boolean remove(Object o) { log("removeO "); return super.remove(o); }
        public boolean containsAll(Collection<?> c) { log("containsAllC "); return super.containsAll(c); }
        public boolean addAll(Collection<? extends E> c) { log("addAllC "); return super.addAll(c); }
        public boolean removeAll(Collection<?> c) { log("removeAllC "); return super.removeAll(c); }
        public boolean retainAll(Collection<?> c) { log("retainAllC "); return super.retainAll(c); }
        public void clear() { log("clear "); super.clear(); }
        public String toString() { log("toString "); return super.toString(); }
        public boolean equals(Object o) { log("equalsO "); return super.equals(o); }
        public int hashCode() { log("hashCode "); return super.hashCode(); }
        public boolean removeIf(Predicate<? super E> f) { log("removeIfP "); return super.removeIf(f); }
    }
    static class OwnLinkedSet<E> extends LinkedHashSet<E> {
        public boolean isEmpty() { log("isEmpty "); return super.isEmpty(); }
        public boolean contains(Object o) { log("containsO "); return super.contains(o); }
        public boolean add(E e) { log("addE "); return super.add(e); }
        public boolean remove(Object o) { log("removeO "); return super.remove(o); }
        public boolean containsAll(Collection<?> c) { log("containsAllC "); return super.containsAll(c); }
        public boolean addAll(Collection<? extends E> c) { log("addAllC "); return super.addAll(c); }
        public boolean removeAll(Collection<?> c) { log("removeAllC "); return super.removeAll(c); }
        public boolean retainAll(Collection<?> c) { log("retainAllC "); return super.retainAll(c); }
        public void clear() { log("clear "); super.clear(); }
        public String toString() { log("toString "); return super.toString(); }
        public boolean equals(Object o) { log("equalsO "); return super.equals(o); }
        public int hashCode() { log("hashCode "); return super.hashCode(); }
        public boolean removeIf(Predicate<? super E> f) { log("removeIfP "); return super.removeIf(f); }
        public void addFirst(E e) { log("addFirstE "); super.addFirst(e); }
        public void addLast(E e) { log("addLastE "); super.addLast(e); }
        public E getFirst() { log("getFirst "); return super.getFirst(); }
        public E getLast() { log("getLast "); return super.getLast(); }
        public E removeFirst() { log("removeFirst "); return super.removeFirst(); }
        public E removeLast() { log("removeLast "); return super.removeLast(); }
    }
    static class OwnTreeSet<E> extends TreeSet<E> {
        public boolean isEmpty() { log("isEmpty "); return super.isEmpty(); }
        public boolean contains(Object o) { log("containsO "); return super.contains(o); }
        public boolean add(E e) { log("addE "); return super.add(e); }
        public boolean remove(Object o) { log("removeO "); return super.remove(o); }
        public boolean containsAll(Collection<?> c) { log("containsAllC "); return super.containsAll(c); }
        public boolean addAll(Collection<? extends E> c) { log("addAllC "); return super.addAll(c); }
        public boolean removeAll(Collection<?> c) { log("removeAllC "); return super.removeAll(c); }
        public boolean retainAll(Collection<?> c) { log("retainAllC "); return super.retainAll(c); }
        public void clear() { log("clear "); super.clear(); }
        public String toString() { log("toString "); return super.toString(); }
        public boolean equals(Object o) { log("equalsO "); return super.equals(o); }
        public int hashCode() { log("hashCode "); return super.hashCode(); }
        public boolean removeIf(Predicate<? super E> f) { log("removeIfP "); return super.removeIf(f); }
        public E first() { log("first "); return super.first(); }
        public E last() { log("last "); return super.last(); }
        public E floor(E e) { log("floorE "); return super.floor(e); }
        public E ceiling(E e) { log("ceilingE "); return super.ceiling(e); }
        public E lower(E e) { log("lowerE "); return super.lower(e); }
        public E higher(E e) { log("higherE "); return super.higher(e); }
        public E pollFirst() { log("pollFirst "); return super.pollFirst(); }
        public E pollLast() { log("pollLast "); return super.pollLast(); }
        public NavigableSet<E> descendingSet() { log("descendingSet "); return super.descendingSet(); }
        public Iterator<E> descendingIterator() { log("descendingIterator "); return super.descendingIterator(); }
        public NavigableSet<E> subSet(E e, boolean a, E f, boolean b) { log("subSetEbEb "); return super.subSet(e, a, f, b); }
        public NavigableSet<E> headSet(E e, boolean a) { log("headSetEb "); return super.headSet(e, a); }
        public NavigableSet<E> tailSet(E e, boolean a) { log("tailSetEb "); return super.tailSet(e, a); }
        public SortedSet<E> subSet(E e, E f) { log("subSetEE "); return super.subSet(e, f); }
        public SortedSet<E> headSet(E e) { log("headSetE "); return super.headSet(e); }
        public SortedSet<E> tailSet(E e) { log("tailSetE "); return super.tailSet(e); }
    }
    static class OwnDeque<E> extends ArrayDeque<E> {
        public boolean isEmpty() { log("isEmpty "); return super.isEmpty(); }
        public boolean contains(Object o) { log("containsO "); return super.contains(o); }
        public boolean add(E e) { log("addE "); return super.add(e); }
        public boolean remove(Object o) { log("removeO "); return super.remove(o); }
        public boolean containsAll(Collection<?> c) { log("containsAllC "); return super.containsAll(c); }
        public boolean addAll(Collection<? extends E> c) { log("addAllC "); return super.addAll(c); }
        public boolean removeAll(Collection<?> c) { log("removeAllC "); return super.removeAll(c); }
        public boolean retainAll(Collection<?> c) { log("retainAllC "); return super.retainAll(c); }
        public void clear() { log("clear "); super.clear(); }
        public String toString() { log("toString "); return super.toString(); }
        public boolean removeIf(Predicate<? super E> f) { log("removeIfP "); return super.removeIf(f); }
        public void addFirst(E e) { log("addFirstE "); super.addFirst(e); }
        public void addLast(E e) { log("addLastE "); super.addLast(e); }
        public E getFirst() { log("getFirst "); return super.getFirst(); }
        public E getLast() { log("getLast "); return super.getLast(); }
        public E removeFirst() { log("removeFirst "); return super.removeFirst(); }
        public E removeLast() { log("removeLast "); return super.removeLast(); }
        public boolean offer(E e) { log("offerE "); return super.offer(e); }
        public E remove() { log("remove "); return super.remove(); }
        public E poll() { log("poll "); return super.poll(); }
        public E element() { log("element "); return super.element(); }
        public E peek() { log("peek "); return super.peek(); }
        public boolean offerFirst(E e) { log("offerFirstE "); return super.offerFirst(e); }
        public boolean offerLast(E e) { log("offerLastE "); return super.offerLast(e); }
        public E pollFirst() { log("pollFirst "); return super.pollFirst(); }
        public E pollLast() { log("pollLast "); return super.pollLast(); }
        public E peekFirst() { log("peekFirst "); return super.peekFirst(); }
        public E peekLast() { log("peekLast "); return super.peekLast(); }
        public void push(E e) { log("pushE "); super.push(e); }
        public E pop() { log("pop "); return super.pop(); }
        public boolean removeFirstOccurrence(Object o) { log("removeFirstOccurrenceO "); return super.removeFirstOccurrence(o); }
        public boolean removeLastOccurrence(Object o) { log("removeLastOccurrenceO "); return super.removeLastOccurrence(o); }
        public Iterator<E> descendingIterator() { log("descendingIterator "); return super.descendingIterator(); }
    }
    static class OwnQueue<E> extends PriorityQueue<E> {
        public boolean isEmpty() { log("isEmpty "); return super.isEmpty(); }
        public boolean contains(Object o) { log("containsO "); return super.contains(o); }
        public boolean add(E e) { log("addE "); return super.add(e); }
        public boolean remove(Object o) { log("removeO "); return super.remove(o); }
        public boolean containsAll(Collection<?> c) { log("containsAllC "); return super.containsAll(c); }
        public boolean addAll(Collection<? extends E> c) { log("addAllC "); return super.addAll(c); }
        public boolean removeAll(Collection<?> c) { log("removeAllC "); return super.removeAll(c); }
        public boolean retainAll(Collection<?> c) { log("retainAllC "); return super.retainAll(c); }
        public void clear() { log("clear "); super.clear(); }
        public String toString() { log("toString "); return super.toString(); }
        public boolean removeIf(Predicate<? super E> f) { log("removeIfP "); return super.removeIf(f); }
        public boolean offer(E e) { log("offerE "); return super.offer(e); }
        public E remove() { log("remove "); return super.remove(); }
        public E poll() { log("poll "); return super.poll(); }
        public E element() { log("element "); return super.element(); }
        public E peek() { log("peek "); return super.peek(); }
    }
    static class OwnVector<E> extends Vector<E> {
        public boolean isEmpty() { log("isEmpty "); return super.isEmpty(); }
        public boolean contains(Object o) { log("containsO "); return super.contains(o); }
        public boolean add(E e) { log("addE "); return super.add(e); }
        public boolean remove(Object o) { log("removeO "); return super.remove(o); }
        public boolean containsAll(Collection<?> c) { log("containsAllC "); return super.containsAll(c); }
        public boolean addAll(Collection<? extends E> c) { log("addAllC "); return super.addAll(c); }
        public boolean removeAll(Collection<?> c) { log("removeAllC "); return super.removeAll(c); }
        public boolean retainAll(Collection<?> c) { log("retainAllC "); return super.retainAll(c); }
        public void clear() { log("clear "); super.clear(); }
        public String toString() { log("toString "); return super.toString(); }
        public E get(int i) { log("geti "); return super.get(i); }
        public E set(int i, E e) { log("setiE "); return super.set(i, e); }
        public void add(int i, E e) { log("addiE "); super.add(i, e); }
        public E remove(int i) { log("removei "); return super.remove(i); }
        public int indexOf(Object o) { log("indexOfO "); return super.indexOf(o); }
        public int lastIndexOf(Object o) { log("lastIndexOfO "); return super.lastIndexOf(o); }
        public boolean addAll(int i, Collection<? extends E> c) { log("addAlliC "); return super.addAll(i, c); }
        public List<E> subList(int a, int b) { log("subListii "); return super.subList(a, b); }
        public boolean equals(Object o) { log("equalsO "); return super.equals(o); }
        public int hashCode() { log("hashCode "); return super.hashCode(); }
        public void sort(Comparator<? super E> c) { log("sortC "); super.sort(c); }
        public void addFirst(E e) { log("addFirstE "); super.addFirst(e); }
        public void addLast(E e) { log("addLastE "); super.addLast(e); }
        public E getFirst() { log("getFirst "); return super.getFirst(); }
        public E getLast() { log("getLast "); return super.getLast(); }
        public E removeFirst() { log("removeFirst "); return super.removeFirst(); }
        public E removeLast() { log("removeLast "); return super.removeLast(); }
        public boolean removeIf(Predicate<? super E> f) { log("removeIfP "); return super.removeIf(f); }
        public E elementAt(int i) { log("elementAti "); return super.elementAt(i); }
        public E firstElement() { log("firstElement "); return super.firstElement(); }
        public E lastElement() { log("lastElement "); return super.lastElement(); }
        public void addElement(E e) { log("addElementE "); super.addElement(e); }
        public void insertElementAt(E e, int i) { log("insertElementAtEi "); super.insertElementAt(e, i); }
        public boolean removeElement(Object o) { log("removeElementO "); return super.removeElement(o); }
        public void removeElementAt(int i) { log("removeElementAti "); super.removeElementAt(i); }
        public void removeAllElements() { log("removeAllElements "); super.removeAllElements(); }
        public void setElementAt(E e, int i) { log("setElementAtEi "); super.setElementAt(e, i); }
        public int capacity() { log("capacity "); return super.capacity(); }
    }
    static class OwnStack<E> extends Stack<E> {
        public boolean isEmpty() { log("isEmpty "); return super.isEmpty(); }
        public boolean contains(Object o) { log("containsO "); return super.contains(o); }
        public boolean add(E e) { log("addE "); return super.add(e); }
        public boolean remove(Object o) { log("removeO "); return super.remove(o); }
        public boolean containsAll(Collection<?> c) { log("containsAllC "); return super.containsAll(c); }
        public boolean addAll(Collection<? extends E> c) { log("addAllC "); return super.addAll(c); }
        public boolean removeAll(Collection<?> c) { log("removeAllC "); return super.removeAll(c); }
        public boolean retainAll(Collection<?> c) { log("retainAllC "); return super.retainAll(c); }
        public void clear() { log("clear "); super.clear(); }
        public String toString() { log("toString "); return super.toString(); }
        public E get(int i) { log("geti "); return super.get(i); }
        public E set(int i, E e) { log("setiE "); return super.set(i, e); }
        public void add(int i, E e) { log("addiE "); super.add(i, e); }
        public E remove(int i) { log("removei "); return super.remove(i); }
        public int indexOf(Object o) { log("indexOfO "); return super.indexOf(o); }
        public int lastIndexOf(Object o) { log("lastIndexOfO "); return super.lastIndexOf(o); }
        public boolean addAll(int i, Collection<? extends E> c) { log("addAlliC "); return super.addAll(i, c); }
        public List<E> subList(int a, int b) { log("subListii "); return super.subList(a, b); }
        public boolean equals(Object o) { log("equalsO "); return super.equals(o); }
        public int hashCode() { log("hashCode "); return super.hashCode(); }
        public void sort(Comparator<? super E> c) { log("sortC "); super.sort(c); }
        public void addFirst(E e) { log("addFirstE "); super.addFirst(e); }
        public void addLast(E e) { log("addLastE "); super.addLast(e); }
        public E getFirst() { log("getFirst "); return super.getFirst(); }
        public E getLast() { log("getLast "); return super.getLast(); }
        public E removeFirst() { log("removeFirst "); return super.removeFirst(); }
        public E removeLast() { log("removeLast "); return super.removeLast(); }
        public boolean removeIf(Predicate<? super E> f) { log("removeIfP "); return super.removeIf(f); }
        public E elementAt(int i) { log("elementAti "); return super.elementAt(i); }
        public E firstElement() { log("firstElement "); return super.firstElement(); }
        public E lastElement() { log("lastElement "); return super.lastElement(); }
        public void addElement(E e) { log("addElementE "); super.addElement(e); }
        public void insertElementAt(E e, int i) { log("insertElementAtEi "); super.insertElementAt(e, i); }
        public boolean removeElement(Object o) { log("removeElementO "); return super.removeElement(o); }
        public void removeElementAt(int i) { log("removeElementAti "); super.removeElementAt(i); }
        public void removeAllElements() { log("removeAllElements "); super.removeAllElements(); }
        public void setElementAt(E e, int i) { log("setElementAtEi "); super.setElementAt(e, i); }
        public int capacity() { log("capacity "); return super.capacity(); }
        public E push(E e) { log("pushE "); return super.push(e); }
        public E pop() { log("pop "); return super.pop(); }
        public E peek() { log("peek "); return super.peek(); }
        public boolean empty() { log("empty "); return super.empty(); }
        public int search(Object o) { log("searchO "); return super.search(o); }
    }
    static int walk(Iterator<?> i) { int s = 0; while (i.hasNext()) s = s * 7 + i.next().hashCode(); return s; }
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
    }
    static int into(Map<Integer, String> to, Map<Integer, String> m) { to.putAll(m); return to.size(); }
    static Object useOwnHashMap(OwnHashMap<Integer, String> m, int use) {
        return switch (use) {
            case 0 -> m.size();
            case 1 -> m.isEmpty();
            case 2 -> m.get(3);
            case 3 -> m.get(99);
            case 4 -> m.containsKey(3);
            case 5 -> m.containsValue("3");
            case 6 -> m.put(3, "x");
            case 7 -> m.put(9, "x");
            case 8 -> { m.putAll(Map.of(7, "7")); yield 0; }
            case 9 -> { m.putAll(new TreeMap<>(Map.of(7, "7", 8, "8"))); yield 0; }
            case 10 -> { m.putAll(Map.of()); yield 0; }
            case 11 -> { m.putAll(new HashMap<>(Map.of(1, "z"))); yield 0; }
            case 12 -> m.remove(3);
            case 13 -> m.remove(99);
            case 14 -> { m.clear(); yield 0; }
            case 15 -> m.toString();
            case 16 -> m.hashCode();
            case 17 -> m.equals(Map.of(1, "1"));
            case 18 -> m.equals(new HashMap<>(m));
            case 19 -> new HashMap<>(m).equals(m);
            case 20 -> m.getOrDefault(3, "d");
            case 21 -> m.getOrDefault(99, "d");
            case 22 -> m.putIfAbsent(3, "y");
            case 23 -> m.putIfAbsent(99, "y");
            case 24 -> m.remove(3, "3");
            case 25 -> m.remove(3, "4");
            case 26 -> m.replace(3, "3", "z");
            case 27 -> m.replace(3, "z");
            case 28 -> m.replace(99, "z");
            case 29 -> m.computeIfAbsent(3, k -> "n");
            case 30 -> m.computeIfAbsent(99, k -> "n");
            case 31 -> m.computeIfAbsent(99, k -> null);
            case 32 -> m.computeIfPresent(3, (k, v) -> v + k);
            case 33 -> m.computeIfPresent(3, (k, v) -> null);
            case 34 -> m.compute(3, (k, v) -> v + k);
            case 35 -> m.compute(99, (k, v) -> v + k);
            case 36 -> m.compute(3, (k, v) -> null);
            case 37 -> m.merge(3, "a", String::concat);
            case 38 -> m.merge(99, "a", String::concat);
            case 39 -> m.merge(3, "a", (v, w) -> null);
            case 40 -> { m.forEach((k, v) -> log(k + v)); yield 0; }
            case 41 -> { m.replaceAll((k, v) -> v + v); yield 0; }
            case 42 -> walk(m.keySet().iterator());
            case 43 -> walk(m.values().iterator());
            case 44 -> walk(m.entrySet().iterator());
            case 45 -> m.keySet().size();
            case 46 -> m.keySet().contains(3);
            case 47 -> m.keySet().remove(3);
            case 48 -> { m.keySet().clear(); yield 0; }
            case 49 -> m.keySet().toString();
            case 50 -> m.keySet().removeAll(List.of(1, 2));
            case 51 -> m.keySet().retainAll(List.of(1, 2));
            case 52 -> m.keySet().equals(Set.of(1));
            case 53 -> m.keySet().hashCode();
            case 54 -> m.keySet().removeIf(k -> k > 3);
            case 55 -> { m.keySet().forEach(k -> log("" + k)); yield 0; }
            case 56 -> m.keySet().toArray().length;
            case 57 -> m.values().size();
            case 58 -> m.values().contains("3");
            case 59 -> m.values().remove("3");
            case 60 -> { m.values().clear(); yield 0; }
            case 61 -> m.values().toString();
            case 62 -> m.values().removeIf(k -> k.equals("3"));
            case 63 -> m.values().removeAll(List.of("1", "2"));
            case 64 -> m.entrySet().size();
            case 65 -> m.entrySet().contains(Map.entry(3, "3"));
            case 66 -> m.entrySet().remove(Map.entry(3, "3"));
            case 67 -> { m.entrySet().clear(); yield 0; }
            case 68 -> m.entrySet().toString();
            case 69 -> m.entrySet().iterator().next().setValue("s");
            case 70 -> m.entrySet().equals(Set.of());
            case 71 -> m.entrySet().hashCode();
            case 72 -> new HashMap<>(m);
            case 73 -> new TreeMap<>(m);
            case 74 -> new LinkedHashMap<>(m);
            case 75 -> new HashMap<Integer, String>().put(1, "" + m);
            case 76 -> into(new HashMap<>(), m);
            case 77 -> into(new TreeMap<>(), m);
            case 78 -> Map.copyOf(m).size();
            case 79 -> Collections.unmodifiableMap(m).toString();
            case 80 -> Collections.unmodifiableMap(m).get(3);
            case 81 -> new ArrayList<>(m.keySet());
            case 82 -> new ArrayList<>(m.values());
            case 83 -> m.entrySet().stream().count();
            case 84 -> m.keySet().stream().map(k -> k + 1).toList();
            default -> 0;
        };
    }
    static void testOwnHashMap(int k) {
        OwnHashMap<Integer, String> m = new OwnHashMap<>();
        on = false;
        for (int i = 1; i <= 5; i++) m.put(i, "" + i);
        on = true;
        Object r;
        try {
            r = useOwnHashMap(m, k);
            r = r == null || r instanceof Comparator ? "" + (r == null) : r instanceof Iterable || r instanceof Map ? "" + r : r;
        } catch (RuntimeException e) {
            r = e;
        }
        on = false;
        System.out.println("OwnHashMap " + k + " = " + r + " " + m);
    }
    static Object useOwnLinkedMap(OwnLinkedMap<Integer, String> m, int use) {
        return switch (use) {
            case 0 -> m.size();
            case 1 -> m.isEmpty();
            case 2 -> m.get(3);
            case 3 -> m.get(99);
            case 4 -> m.containsKey(3);
            case 5 -> m.containsValue("3");
            case 6 -> m.put(3, "x");
            case 7 -> m.put(9, "x");
            case 8 -> { m.putAll(Map.of(7, "7")); yield 0; }
            case 9 -> { m.putAll(new TreeMap<>(Map.of(7, "7", 8, "8"))); yield 0; }
            case 10 -> { m.putAll(Map.of()); yield 0; }
            case 11 -> { m.putAll(new HashMap<>(Map.of(1, "z"))); yield 0; }
            case 12 -> m.remove(3);
            case 13 -> m.remove(99);
            case 14 -> { m.clear(); yield 0; }
            case 15 -> m.toString();
            case 16 -> m.hashCode();
            case 17 -> m.equals(Map.of(1, "1"));
            case 18 -> m.equals(new HashMap<>(m));
            case 19 -> new HashMap<>(m).equals(m);
            case 20 -> m.getOrDefault(3, "d");
            case 21 -> m.getOrDefault(99, "d");
            case 22 -> m.putIfAbsent(3, "y");
            case 23 -> m.putIfAbsent(99, "y");
            case 24 -> m.remove(3, "3");
            case 25 -> m.remove(3, "4");
            case 26 -> m.replace(3, "3", "z");
            case 27 -> m.replace(3, "z");
            case 28 -> m.replace(99, "z");
            case 29 -> m.computeIfAbsent(3, k -> "n");
            case 30 -> m.computeIfAbsent(99, k -> "n");
            case 31 -> m.computeIfAbsent(99, k -> null);
            case 32 -> m.computeIfPresent(3, (k, v) -> v + k);
            case 33 -> m.computeIfPresent(3, (k, v) -> null);
            case 34 -> m.compute(3, (k, v) -> v + k);
            case 35 -> m.compute(99, (k, v) -> v + k);
            case 36 -> m.compute(3, (k, v) -> null);
            case 37 -> m.merge(3, "a", String::concat);
            case 38 -> m.merge(99, "a", String::concat);
            case 39 -> m.merge(3, "a", (v, w) -> null);
            case 40 -> { m.forEach((k, v) -> log(k + v)); yield 0; }
            case 41 -> { m.replaceAll((k, v) -> v + v); yield 0; }
            case 42 -> walk(m.keySet().iterator());
            case 43 -> walk(m.values().iterator());
            case 44 -> walk(m.entrySet().iterator());
            case 45 -> m.keySet().size();
            case 46 -> m.keySet().contains(3);
            case 47 -> m.keySet().remove(3);
            case 48 -> { m.keySet().clear(); yield 0; }
            case 49 -> m.keySet().toString();
            case 50 -> m.keySet().removeAll(List.of(1, 2));
            case 51 -> m.keySet().retainAll(List.of(1, 2));
            case 52 -> m.keySet().equals(Set.of(1));
            case 53 -> m.keySet().hashCode();
            case 54 -> m.keySet().removeIf(k -> k > 3);
            case 55 -> { m.keySet().forEach(k -> log("" + k)); yield 0; }
            case 56 -> m.keySet().toArray().length;
            case 57 -> m.values().size();
            case 58 -> m.values().contains("3");
            case 59 -> m.values().remove("3");
            case 60 -> { m.values().clear(); yield 0; }
            case 61 -> m.values().toString();
            case 62 -> m.values().removeIf(k -> k.equals("3"));
            case 63 -> m.values().removeAll(List.of("1", "2"));
            case 64 -> m.entrySet().size();
            case 65 -> m.entrySet().contains(Map.entry(3, "3"));
            case 66 -> m.entrySet().remove(Map.entry(3, "3"));
            case 67 -> { m.entrySet().clear(); yield 0; }
            case 68 -> m.entrySet().toString();
            case 69 -> m.entrySet().iterator().next().setValue("s");
            case 70 -> m.entrySet().equals(Set.of());
            case 71 -> m.entrySet().hashCode();
            case 72 -> new HashMap<>(m);
            case 73 -> new TreeMap<>(m);
            case 74 -> new LinkedHashMap<>(m);
            case 75 -> new HashMap<Integer, String>().put(1, "" + m);
            case 76 -> into(new HashMap<>(), m);
            case 77 -> into(new TreeMap<>(), m);
            case 78 -> Map.copyOf(m).size();
            case 79 -> Collections.unmodifiableMap(m).toString();
            case 80 -> Collections.unmodifiableMap(m).get(3);
            case 81 -> new ArrayList<>(m.keySet());
            case 82 -> new ArrayList<>(m.values());
            case 83 -> m.entrySet().stream().count();
            case 84 -> m.keySet().stream().map(k -> k + 1).toList();
            case 85 -> m.firstEntry();
            case 86 -> m.lastEntry();
            case 87 -> m.pollFirstEntry();
            case 88 -> m.pollLastEntry();
            case 89 -> m.putFirst(3, "f");
            case 90 -> m.putFirst(9, "f");
            case 91 -> m.putLast(1, "l");
            case 92 -> m.putLast(9, "l");
            case 93 -> m.reversed().toString();
            case 94 -> m.reversed().get(3);
            case 95 -> m.reversed().put(9, "r");
            case 96 -> m.reversed().remove(3);
            case 97 -> m.reversed().firstEntry();
            case 98 -> m.reversed().size();
            case 99 -> m.reversed().pollFirstEntry();
            case 100 -> m.sequencedKeySet().getFirst();
            case 101 -> m.sequencedKeySet().removeLast();
            case 102 -> m.sequencedValues().getLast();
            case 103 -> m.sequencedKeySet().reversed().toString();
            case 104 -> m.sequencedEntrySet().getFirst();
            case 105 -> m.reversed().keySet().toString();
            default -> 0;
        };
    }
    static void testOwnLinkedMap(int k) {
        OwnLinkedMap<Integer, String> m = new OwnLinkedMap<>();
        on = false;
        for (int i = 1; i <= 5; i++) m.put(i, "" + i);
        on = true;
        Object r;
        try {
            r = useOwnLinkedMap(m, k);
            r = r == null || r instanceof Comparator ? "" + (r == null) : r instanceof Iterable || r instanceof Map ? "" + r : r;
        } catch (RuntimeException e) {
            r = e;
        }
        on = false;
        System.out.println("OwnLinkedMap " + k + " = " + r + " " + m);
    }
    static Object useOwnTreeMap(OwnTreeMap<Integer, String> m, int use) {
        return switch (use) {
            case 0 -> m.size();
            case 1 -> m.isEmpty();
            case 2 -> m.get(3);
            case 3 -> m.get(99);
            case 4 -> m.containsKey(3);
            case 5 -> m.containsValue("3");
            case 6 -> m.put(3, "x");
            case 7 -> m.put(9, "x");
            case 8 -> { m.putAll(Map.of(7, "7")); yield 0; }
            case 9 -> { m.putAll(new TreeMap<>(Map.of(7, "7", 8, "8"))); yield 0; }
            case 10 -> { m.putAll(Map.of()); yield 0; }
            case 11 -> { m.putAll(new HashMap<>(Map.of(1, "z"))); yield 0; }
            case 12 -> m.remove(3);
            case 13 -> m.remove(99);
            case 14 -> { m.clear(); yield 0; }
            case 15 -> m.toString();
            case 16 -> m.hashCode();
            case 17 -> m.equals(Map.of(1, "1"));
            case 18 -> m.equals(new HashMap<>(m));
            case 19 -> new HashMap<>(m).equals(m);
            case 20 -> m.getOrDefault(3, "d");
            case 21 -> m.getOrDefault(99, "d");
            case 22 -> m.putIfAbsent(3, "y");
            case 23 -> m.putIfAbsent(99, "y");
            case 24 -> m.remove(3, "3");
            case 25 -> m.remove(3, "4");
            case 26 -> m.replace(3, "3", "z");
            case 27 -> m.replace(3, "z");
            case 28 -> m.replace(99, "z");
            case 29 -> m.computeIfAbsent(3, k -> "n");
            case 30 -> m.computeIfAbsent(99, k -> "n");
            case 31 -> m.computeIfAbsent(99, k -> null);
            case 32 -> m.computeIfPresent(3, (k, v) -> v + k);
            case 33 -> m.computeIfPresent(3, (k, v) -> null);
            case 34 -> m.compute(3, (k, v) -> v + k);
            case 35 -> m.compute(99, (k, v) -> v + k);
            case 36 -> m.compute(3, (k, v) -> null);
            case 37 -> m.merge(3, "a", String::concat);
            case 38 -> m.merge(99, "a", String::concat);
            case 39 -> m.merge(3, "a", (v, w) -> null);
            case 40 -> { m.forEach((k, v) -> log(k + v)); yield 0; }
            case 41 -> { m.replaceAll((k, v) -> v + v); yield 0; }
            case 42 -> walk(m.keySet().iterator());
            case 43 -> walk(m.values().iterator());
            case 44 -> walk(m.entrySet().iterator());
            case 45 -> m.keySet().size();
            case 46 -> m.keySet().contains(3);
            case 47 -> m.keySet().remove(3);
            case 48 -> { m.keySet().clear(); yield 0; }
            case 49 -> m.keySet().toString();
            case 50 -> m.keySet().removeAll(List.of(1, 2));
            case 51 -> m.keySet().retainAll(List.of(1, 2));
            case 52 -> m.keySet().equals(Set.of(1));
            case 53 -> m.keySet().hashCode();
            case 54 -> m.keySet().removeIf(k -> k > 3);
            case 55 -> { m.keySet().forEach(k -> log("" + k)); yield 0; }
            case 56 -> m.keySet().toArray().length;
            case 57 -> m.values().size();
            case 58 -> m.values().contains("3");
            case 59 -> m.values().remove("3");
            case 60 -> { m.values().clear(); yield 0; }
            case 61 -> m.values().toString();
            case 62 -> m.values().removeIf(k -> k.equals("3"));
            case 63 -> m.values().removeAll(List.of("1", "2"));
            case 64 -> m.entrySet().size();
            case 65 -> m.entrySet().contains(Map.entry(3, "3"));
            case 66 -> m.entrySet().remove(Map.entry(3, "3"));
            case 67 -> { m.entrySet().clear(); yield 0; }
            case 68 -> m.entrySet().toString();
            case 69 -> m.entrySet().iterator().next().setValue("s");
            case 70 -> m.entrySet().equals(Set.of());
            case 71 -> m.entrySet().hashCode();
            case 72 -> new HashMap<>(m);
            case 73 -> new TreeMap<>(m);
            case 74 -> new LinkedHashMap<>(m);
            case 75 -> new HashMap<Integer, String>().put(1, "" + m);
            case 76 -> into(new HashMap<>(), m);
            case 77 -> into(new TreeMap<>(), m);
            case 78 -> Map.copyOf(m).size();
            case 79 -> Collections.unmodifiableMap(m).toString();
            case 80 -> Collections.unmodifiableMap(m).get(3);
            case 81 -> new ArrayList<>(m.keySet());
            case 82 -> new ArrayList<>(m.values());
            case 83 -> m.entrySet().stream().count();
            case 84 -> m.keySet().stream().map(k -> k + 1).toList();
            case 85 -> m.firstEntry();
            case 86 -> m.lastEntry();
            case 87 -> m.pollFirstEntry();
            case 88 -> m.pollLastEntry();
            case 89 -> m.firstKey();
            case 90 -> m.lastKey();
            case 91 -> m.floorKey(3);
            case 92 -> m.floorEntry(0);
            case 93 -> m.ceilingKey(4);
            case 94 -> m.ceilingEntry(9);
            case 95 -> m.lowerKey(3);
            case 96 -> m.lowerEntry(1);
            case 97 -> m.higherKey(3);
            case 98 -> m.higherEntry(5);
            case 99 -> m.descendingMap();
            case 100 -> m.descendingMap().get(3);
            case 101 -> m.descendingMap().put(9, "9");
            case 102 -> m.navigableKeySet().first();
            case 103 -> m.descendingKeySet();
            case 104 -> m.descendingKeySet().pollFirst();
            case 105 -> m.navigableKeySet().pollLast();
            case 106 -> m.navigableKeySet().floor(3);
            case 107 -> m.navigableKeySet().size();
            case 108 -> m.subMap(2, 4);
            case 109 -> m.subMap(2, 4).size();
            case 110 -> m.subMap(2, 4).get(3);
            case 111 -> m.subMap(2, 4).put(3, "p");
            case 112 -> m.subMap(2, 4).remove(3);
            case 113 -> { m.subMap(2, 4).clear(); yield 0; }
            case 114 -> m.headMap(3).lastKey();
            case 115 -> m.tailMap(3);
            case 116 -> m.tailMap(3, false).firstEntry();
            case 117 -> m.headMap(3, true).pollLastEntry();
            case 118 -> m.subMap(2, true, 4, true).keySet();
            case 119 -> m.subMap(2, true, 4, true).descendingMap();
            case 120 -> m.subMap(2, 4).entrySet().size();
            case 121 -> m.subMap(2, 4).isEmpty();
            case 122 -> m.tailMap(3).values();
            case 123 -> m.headMap(3).containsKey(1);
            case 124 -> m.comparator();
            default -> 0;
        };
    }
    static void testOwnTreeMap(int k) {
        OwnTreeMap<Integer, String> m = new OwnTreeMap<>();
        on = false;
        for (int i = 1; i <= 5; i++) m.put(i, "" + i);
        on = true;
        Object r;
        try {
            r = useOwnTreeMap(m, k);
            r = r == null || r instanceof Comparator ? "" + (r == null) : r instanceof Iterable || r instanceof Map ? "" + r : r;
        } catch (RuntimeException e) {
            r = e;
        }
        on = false;
        System.out.println("OwnTreeMap " + k + " = " + r + " " + m);
    }
    static Object useOwnHashSet(OwnHashSet<Integer> l, int use) {
        return switch (use) {
            case 0 -> l.size();
            case 1 -> l.isEmpty();
            case 2 -> l.contains(3);
            case 3 -> l.contains(99);
            case 4 -> walk(l.iterator());
            case 5 -> l.toArray().length;
            case 6 -> l.toArray(new Object[0]).length;
            case 7 -> l.toArray(new Object[9]).length;
            case 8 -> l.add(3);
            case 9 -> l.remove((Object) 3);
            case 10 -> l.remove((Object) 99);
            case 11 -> l.containsAll(List.of(1, 2));
            case 12 -> l.addAll(List.of(7, 8));
            case 13 -> l.addAll(List.of());
            case 14 -> l.removeAll(List.of(1, 9));
            case 15 -> l.removeAll(List.of(50));
            case 16 -> l.retainAll(List.of(1, 2));
            case 17 -> l.retainAll(List.of(1, 2, 3, 4, 5));
            case 18 -> clear(l);
            case 19 -> l.toString();
            case 20 -> l.equals(Set.of(1, 2));
            case 21 -> l.equals(new HashSet<>(l));
            case 22 -> new HashSet<>(l).equals(l);
            case 23 -> l.hashCode();
            case 24 -> l.removeIf(x -> x > 3);
            case 25 -> { l.forEach(x -> log("" + x)); yield 0; }
            case 26 -> l.stream().map(x -> x + 1).toList();
            case 27 -> new HashSet<>(l);
            case 28 -> new TreeSet<>(l);
            case 29 -> new ArrayList<>(l);
            case 30 -> new ArrayDeque<>(l);
            case 31 -> new PriorityQueue<>(l);
            case 32 -> Set.copyOf(l).size();
            case 33 -> Collections.unmodifiableCollection(l).toString();
            case 34 -> Collections.max(l);
            case 35 -> Collections.addAll(l, 8, 9);
            case 36 -> change(l.iterator());
            case 37 -> l.addAll(new TreeSet<>(Set.of(9, 10)));
            default -> 0;
        };
    }
    static void testOwnHashSet(int k) {
        OwnHashSet<Integer> l = new OwnHashSet<>();
        on = false;
        for (int i = 1; i <= 5; i++) l.add(i);
        on = true;
        Object r;
        try {
            r = useOwnHashSet(l, k);
            r = r == null || r instanceof Comparator ? "" + (r == null) : r instanceof Iterable || r instanceof Map ? "" + r : r;
        } catch (RuntimeException e) {
            r = e;
        }
        on = false;
        System.out.println("OwnHashSet " + k + " = " + r + " " + l);
    }
    static Object useOwnLinkedSet(OwnLinkedSet<Integer> l, int use) {
        return switch (use) {
            case 0 -> l.size();
            case 1 -> l.isEmpty();
            case 2 -> l.contains(3);
            case 3 -> l.contains(99);
            case 4 -> walk(l.iterator());
            case 5 -> l.toArray().length;
            case 6 -> l.toArray(new Object[0]).length;
            case 7 -> l.toArray(new Object[9]).length;
            case 8 -> l.add(3);
            case 9 -> l.remove((Object) 3);
            case 10 -> l.remove((Object) 99);
            case 11 -> l.containsAll(List.of(1, 2));
            case 12 -> l.addAll(List.of(7, 8));
            case 13 -> l.addAll(List.of());
            case 14 -> l.removeAll(List.of(1, 9));
            case 15 -> l.removeAll(List.of(50));
            case 16 -> l.retainAll(List.of(1, 2));
            case 17 -> l.retainAll(List.of(1, 2, 3, 4, 5));
            case 18 -> clear(l);
            case 19 -> l.toString();
            case 20 -> l.equals(Set.of(1, 2));
            case 21 -> l.equals(new HashSet<>(l));
            case 22 -> new HashSet<>(l).equals(l);
            case 23 -> l.hashCode();
            case 24 -> l.removeIf(x -> x > 3);
            case 25 -> { l.forEach(x -> log("" + x)); yield 0; }
            case 26 -> l.stream().map(x -> x + 1).toList();
            case 27 -> new HashSet<>(l);
            case 28 -> new TreeSet<>(l);
            case 29 -> new ArrayList<>(l);
            case 30 -> new ArrayDeque<>(l);
            case 31 -> new PriorityQueue<>(l);
            case 32 -> Set.copyOf(l).size();
            case 33 -> Collections.unmodifiableCollection(l).toString();
            case 34 -> Collections.max(l);
            case 35 -> Collections.addAll(l, 8, 9);
            case 36 -> change(l.iterator());
            case 37 -> l.addAll(new TreeSet<>(Set.of(9, 10)));
            case 38 -> l.getFirst();
            case 39 -> l.getLast();
            case 40 -> l.removeFirst();
            case 41 -> l.removeLast();
            case 42 -> { l.addFirst(3); yield 0; }
            case 43 -> { l.addFirst(9); yield 0; }
            case 44 -> { l.addLast(1); yield 0; }
            case 45 -> { l.addLast(9); yield 0; }
            case 46 -> l.reversed().toString();
            case 47 -> l.reversed().getFirst();
            default -> 0;
        };
    }
    static void testOwnLinkedSet(int k) {
        OwnLinkedSet<Integer> l = new OwnLinkedSet<>();
        on = false;
        for (int i = 1; i <= 5; i++) l.add(i);
        on = true;
        Object r;
        try {
            r = useOwnLinkedSet(l, k);
            r = r == null || r instanceof Comparator ? "" + (r == null) : r instanceof Iterable || r instanceof Map ? "" + r : r;
        } catch (RuntimeException e) {
            r = e;
        }
        on = false;
        System.out.println("OwnLinkedSet " + k + " = " + r + " " + l);
    }
    static Object useOwnTreeSet(OwnTreeSet<Integer> l, int use) {
        return switch (use) {
            case 0 -> l.size();
            case 1 -> l.isEmpty();
            case 2 -> l.contains(3);
            case 3 -> l.contains(99);
            case 4 -> walk(l.iterator());
            case 5 -> l.toArray().length;
            case 6 -> l.toArray(new Object[0]).length;
            case 7 -> l.toArray(new Object[9]).length;
            case 8 -> l.add(3);
            case 9 -> l.remove((Object) 3);
            case 10 -> l.remove((Object) 99);
            case 11 -> l.containsAll(List.of(1, 2));
            case 12 -> l.addAll(List.of(7, 8));
            case 13 -> l.addAll(List.of());
            case 14 -> l.removeAll(List.of(1, 9));
            case 15 -> l.removeAll(List.of(50));
            case 16 -> l.retainAll(List.of(1, 2));
            case 17 -> l.retainAll(List.of(1, 2, 3, 4, 5));
            case 18 -> clear(l);
            case 19 -> l.toString();
            case 20 -> l.equals(Set.of(1, 2));
            case 21 -> l.equals(new HashSet<>(l));
            case 22 -> new HashSet<>(l).equals(l);
            case 23 -> l.hashCode();
            case 24 -> l.removeIf(x -> x > 3);
            case 25 -> { l.forEach(x -> log("" + x)); yield 0; }
            case 26 -> l.stream().map(x -> x + 1).toList();
            case 27 -> new HashSet<>(l);
            case 28 -> new TreeSet<>(l);
            case 29 -> new ArrayList<>(l);
            case 30 -> new ArrayDeque<>(l);
            case 31 -> new PriorityQueue<>(l);
            case 32 -> Set.copyOf(l).size();
            case 33 -> Collections.unmodifiableCollection(l).toString();
            case 34 -> Collections.max(l);
            case 35 -> Collections.addAll(l, 8, 9);
            case 36 -> change(l.iterator());
            case 37 -> l.addAll(new TreeSet<>(Set.of(9, 10)));
            case 38 -> l.first();
            case 39 -> l.last();
            case 40 -> l.comparator();
            case 41 -> l.floor(3);
            case 42 -> l.ceiling(9);
            case 43 -> l.lower(3);
            case 44 -> l.higher(3);
            case 45 -> l.pollFirst();
            case 46 -> l.pollLast();
            case 47 -> l.descendingSet();
            case 48 -> l.descendingSet().first();
            case 49 -> l.descendingSet().add(9);
            case 50 -> walk(l.descendingIterator());
            case 51 -> l.subSet(2, 4);
            case 52 -> l.subSet(2, 4).size();
            case 53 -> l.subSet(2, 4).add(3);
            case 54 -> l.subSet(2, 4).remove(3);
            case 55 -> { l.subSet(2, 4).clear(); yield 0; }
            case 56 -> l.headSet(3).last();
            case 57 -> l.tailSet(3);
            case 58 -> l.tailSet(3, false).pollFirst();
            case 59 -> l.subSet(2, true, 4, true).descendingSet();
            case 60 -> l.headSet(3, true).contains(3);
            case 61 -> new TreeSet<>((SortedSet<Integer>) l);
            case 62 -> l.getFirst();
            case 63 -> l.getLast();
            case 64 -> l.removeFirst();
            case 65 -> l.removeLast();
            case 66 -> l.reversed().toString();
            default -> 0;
        };
    }
    static void testOwnTreeSet(int k) {
        OwnTreeSet<Integer> l = new OwnTreeSet<>();
        on = false;
        for (int i = 1; i <= 5; i++) l.add(i);
        on = true;
        Object r;
        try {
            r = useOwnTreeSet(l, k);
            r = r == null || r instanceof Comparator ? "" + (r == null) : r instanceof Iterable || r instanceof Map ? "" + r : r;
        } catch (RuntimeException e) {
            r = e;
        }
        on = false;
        System.out.println("OwnTreeSet " + k + " = " + r + " " + l);
    }
    static Object useOwnDeque(OwnDeque<Integer> l, int use) {
        return switch (use) {
            case 0 -> l.size();
            case 1 -> l.isEmpty();
            case 2 -> l.contains(3);
            case 3 -> l.contains(99);
            case 4 -> walk(l.iterator());
            case 5 -> l.toArray().length;
            case 6 -> l.toArray(new Object[0]).length;
            case 7 -> l.toArray(new Object[9]).length;
            case 8 -> l.add(3);
            case 9 -> l.remove((Object) 3);
            case 10 -> l.remove((Object) 99);
            case 11 -> l.containsAll(List.of(1, 2));
            case 12 -> l.addAll(List.of(7, 8));
            case 13 -> l.addAll(List.of());
            case 14 -> l.removeAll(List.of(1, 9));
            case 15 -> l.removeAll(List.of(50));
            case 16 -> l.retainAll(List.of(1, 2));
            case 17 -> l.retainAll(List.of(1, 2, 3, 4, 5));
            case 18 -> clear(l);
            case 19 -> l.toString();
            case 20 -> l.equals(Set.of(1, 2));
            case 21 -> l.equals(new HashSet<>(l));
            case 22 -> new HashSet<>(l).equals(l);
            case 23 -> l.removeIf(x -> x > 3);
            case 24 -> { l.forEach(x -> log("" + x)); yield 0; }
            case 25 -> l.stream().map(x -> x + 1).toList();
            case 26 -> new HashSet<>(l);
            case 27 -> new TreeSet<>(l);
            case 28 -> new ArrayList<>(l);
            case 29 -> new ArrayDeque<>(l);
            case 30 -> new PriorityQueue<>(l);
            case 31 -> Set.copyOf(l).size();
            case 32 -> Collections.unmodifiableCollection(l).toString();
            case 33 -> Collections.max(l);
            case 34 -> Collections.addAll(l, 8, 9);
            case 35 -> change(l.iterator());
            case 36 -> l.addAll(new TreeSet<>(Set.of(9, 10)));
            case 37 -> l.getFirst();
            case 38 -> l.getLast();
            case 39 -> l.removeFirst();
            case 40 -> l.removeLast();
            case 41 -> { l.addFirst(3); yield 0; }
            case 42 -> { l.addFirst(9); yield 0; }
            case 43 -> { l.addLast(1); yield 0; }
            case 44 -> { l.addLast(9); yield 0; }
            case 45 -> l.reversed().toString();
            case 46 -> l.reversed().getFirst();
            case 47 -> l.offer(4);
            case 48 -> l.remove();
            case 49 -> l.poll();
            case 50 -> l.element();
            case 51 -> l.peek();
            case 52 -> l.offerFirst(1);
            case 53 -> l.offerLast(2);
            case 54 -> l.pollFirst();
            case 55 -> l.pollLast();
            case 56 -> l.peekFirst();
            case 57 -> l.peekLast();
            case 58 -> { l.push(42); yield 0; }
            case 59 -> l.pop();
            case 60 -> l.removeFirstOccurrence(3);
            case 61 -> l.removeLastOccurrence(3);
            case 62 -> walk(l.descendingIterator());
            default -> 0;
        };
    }
    static void testOwnDeque(int k) {
        OwnDeque<Integer> l = new OwnDeque<>();
        on = false;
        for (int i = 1; i <= 5; i++) l.add(i);
        on = true;
        Object r;
        try {
            r = useOwnDeque(l, k);
            r = r == null || r instanceof Comparator ? "" + (r == null) : r instanceof Iterable || r instanceof Map ? "" + r : r;
        } catch (RuntimeException e) {
            r = e;
        }
        on = false;
        System.out.println("OwnDeque " + k + " = " + r + " " + l);
    }
    static Object useOwnQueue(OwnQueue<Integer> l, int use) {
        return switch (use) {
            case 0 -> l.size();
            case 1 -> l.isEmpty();
            case 2 -> l.contains(3);
            case 3 -> l.contains(99);
            case 4 -> walk(l.iterator());
            case 5 -> l.toArray().length;
            case 6 -> l.toArray(new Object[0]).length;
            case 7 -> l.toArray(new Object[9]).length;
            case 8 -> l.add(3);
            case 9 -> l.remove((Object) 3);
            case 10 -> l.remove((Object) 99);
            case 11 -> l.containsAll(List.of(1, 2));
            case 12 -> l.addAll(List.of(7, 8));
            case 13 -> l.addAll(List.of());
            case 14 -> l.removeAll(List.of(1, 9));
            case 15 -> l.removeAll(List.of(50));
            case 16 -> l.retainAll(List.of(1, 2));
            case 17 -> l.retainAll(List.of(1, 2, 3, 4, 5));
            case 18 -> clear(l);
            case 19 -> l.toString();
            case 20 -> l.equals(Set.of(1, 2));
            case 21 -> l.equals(new HashSet<>(l));
            case 22 -> new HashSet<>(l).equals(l);
            case 23 -> l.removeIf(x -> x > 3);
            case 24 -> { l.forEach(x -> log("" + x)); yield 0; }
            case 25 -> l.stream().map(x -> x + 1).toList();
            case 26 -> new HashSet<>(l);
            case 27 -> new TreeSet<>(l);
            case 28 -> new ArrayList<>(l);
            case 29 -> new ArrayDeque<>(l);
            case 30 -> new PriorityQueue<>(l);
            case 31 -> Set.copyOf(l).size();
            case 32 -> Collections.unmodifiableCollection(l).toString();
            case 33 -> Collections.max(l);
            case 34 -> Collections.addAll(l, 8, 9);
            case 35 -> change(l.iterator());
            case 36 -> l.addAll(new TreeSet<>(Set.of(9, 10)));
            case 37 -> l.offer(4);
            case 38 -> l.remove();
            case 39 -> l.poll();
            case 40 -> l.element();
            case 41 -> l.peek();
            default -> 0;
        };
    }
    static void testOwnQueue(int k) {
        OwnQueue<Integer> l = new OwnQueue<>();
        on = false;
        for (int i = 1; i <= 5; i++) l.add(i);
        on = true;
        Object r;
        try {
            r = useOwnQueue(l, k);
            r = r == null || r instanceof Comparator ? "" + (r == null) : r instanceof Iterable || r instanceof Map ? "" + r : r;
        } catch (RuntimeException e) {
            r = e;
        }
        on = false;
        System.out.println("OwnQueue " + k + " = " + r + " " + l);
    }
    static Object useOwnVector(OwnVector<Integer> l, int use) {
        return switch (use) {
            case 0 -> l.size();
            case 1 -> l.isEmpty();
            case 2 -> l.contains(3);
            case 3 -> l.contains(99);
            case 4 -> walk(l.iterator());
            case 5 -> l.toArray().length;
            case 6 -> l.toArray(new Object[0]).length;
            case 7 -> l.toArray(new Object[9]).length;
            case 8 -> l.add(3);
            case 9 -> l.remove((Object) 3);
            case 10 -> l.remove((Object) 99);
            case 11 -> l.containsAll(List.of(1, 2));
            case 12 -> l.addAll(List.of(7, 8));
            case 13 -> l.addAll(List.of());
            case 14 -> l.removeAll(List.of(1, 9));
            case 15 -> l.removeAll(List.of(50));
            case 16 -> l.retainAll(List.of(1, 2));
            case 17 -> l.retainAll(List.of(1, 2, 3, 4, 5));
            case 18 -> clear(l);
            case 19 -> l.toString();
            case 20 -> l.get(2);
            case 21 -> l.set(1, 7);
            case 22 -> add(l);
            case 23 -> l.remove(1);
            case 24 -> l.indexOf(3);
            case 25 -> l.indexOf(99);
            case 26 -> l.lastIndexOf(3);
            case 27 -> l.lastIndexOf(99);
            case 28 -> l.addAll(1, List.of(7, 8));
            case 29 -> l.addAll(1, List.of());
            case 30 -> l.subList(1, 3);
            case 31 -> l.equals(List.of(1, 2, 3, 4, 5));
            case 32 -> l.equals(List.of(1, 2));
            case 33 -> l.equals(null);
            case 34 -> l.hashCode();
            case 35 -> sort(l, null);
            case 36 -> sort(l, Collections.reverseOrder());
            case 37 -> first(l);
            case 38 -> last(l);
            case 39 -> l.getFirst();
            case 40 -> l.getLast();
            case 41 -> l.removeFirst();
            case 42 -> l.removeLast();
            case 43 -> change(l.iterator());
            case 44 -> clear(l.subList(1, 3));
            case 45 -> l.subList(1, 4).remove(1);
            case 46 -> add(l.subList(1, 4));
            case 47 -> l.subList(1, 4).addAll(List.of(6, 6));
            case 48 -> l.subList(1, 4).indexOf(3);
            case 49 -> l.subList(0, 4).set(1, 9);
            case 50 -> l.subList(1, 4).subList(1, 2).get(0);
            case 51 -> l.subList(1, 4).equals(List.of(2, 3, 4));
            case 52 -> l.subList(1, 4).contains(4);
            case 53 -> sort(l.subList(1, 4), Collections.reverseOrder());
            case 54 -> l.subList(1, 4).toArray().length;
            case 55 -> l.reversed().get(1);
            case 56 -> l.reversed().toString();
            case 57 -> walk(l.reversed().iterator());
            case 58 -> l.reversed().add(5);
            case 59 -> l.reversed().remove(0);
            case 60 -> l.reversed().indexOf(2);
            case 61 -> sorted(l);
            case 62 -> Collections.max(l);
            case 63 -> Collections.min(l);
            case 64 -> reverse(l);
            case 65 -> swap(l);
            case 66 -> fill(l);
            case 67 -> Collections.frequency(l, 3);
            case 68 -> Collections.addAll(l, 8, 9);
            case 69 -> Collections.binarySearch(l, 4);
            case 70 -> Collections.unmodifiableList(l).toString();
            case 71 -> Collections.unmodifiableList(l).get(1);
            case 72 -> new ArrayList<>(l).size();
            case 73 -> new LinkedList<>(l).size();
            case 74 -> List.copyOf(l).size();
            case 75 -> loop(l);
            case 76 -> String.valueOf(l).length();
            case 77 -> removeAll(l);
            case 78 -> l.removeLast();
            case 79 -> rotate(l);
            case 80 -> l.equals(l);
            case 81 -> l.elementAt(2);
            case 82 -> l.firstElement();
            case 83 -> l.lastElement();
            case 84 -> { l.addElement(9); yield 0; }
            case 85 -> { l.insertElementAt(9, 1); yield 0; }
            case 86 -> l.removeElement(3);
            case 87 -> { l.removeElementAt(1); yield 0; }
            case 88 -> { l.removeAllElements(); yield 0; }
            case 89 -> { l.setElementAt(9, 1); yield 0; }
            case 90 -> walk(l.elements().asIterator());
            case 91 -> l.capacity();
            case 92 -> l.removeIf(x -> x > 3);
            case 93 -> { l.forEach(x -> log("" + x)); yield 0; }
            default -> 0;
        };
    }
    static void testOwnVector(int k) {
        OwnVector<Integer> l = new OwnVector<>();
        on = false;
        for (int i = 1; i <= 5; i++) l.add(i);
        on = true;
        Object r;
        try {
            r = useOwnVector(l, k);
            r = r == null || r instanceof Comparator ? "" + (r == null) : r instanceof Iterable || r instanceof Map ? "" + r : r;
        } catch (RuntimeException e) {
            r = e;
        }
        on = false;
        System.out.println("OwnVector " + k + " = " + r + " " + l);
    }
    static Object useOwnStack(OwnStack<Integer> l, int use) {
        return switch (use) {
            case 0 -> l.size();
            case 1 -> l.isEmpty();
            case 2 -> l.contains(3);
            case 3 -> l.contains(99);
            case 4 -> walk(l.iterator());
            case 5 -> l.toArray().length;
            case 6 -> l.toArray(new Object[0]).length;
            case 7 -> l.toArray(new Object[9]).length;
            case 8 -> l.add(3);
            case 9 -> l.remove((Object) 3);
            case 10 -> l.remove((Object) 99);
            case 11 -> l.containsAll(List.of(1, 2));
            case 12 -> l.addAll(List.of(7, 8));
            case 13 -> l.addAll(List.of());
            case 14 -> l.removeAll(List.of(1, 9));
            case 15 -> l.removeAll(List.of(50));
            case 16 -> l.retainAll(List.of(1, 2));
            case 17 -> l.retainAll(List.of(1, 2, 3, 4, 5));
            case 18 -> clear(l);
            case 19 -> l.toString();
            case 20 -> l.get(2);
            case 21 -> l.set(1, 7);
            case 22 -> add(l);
            case 23 -> l.remove(1);
            case 24 -> l.indexOf(3);
            case 25 -> l.indexOf(99);
            case 26 -> l.lastIndexOf(3);
            case 27 -> l.lastIndexOf(99);
            case 28 -> l.addAll(1, List.of(7, 8));
            case 29 -> l.addAll(1, List.of());
            case 30 -> l.subList(1, 3);
            case 31 -> l.equals(List.of(1, 2, 3, 4, 5));
            case 32 -> l.equals(List.of(1, 2));
            case 33 -> l.equals(null);
            case 34 -> l.hashCode();
            case 35 -> sort(l, null);
            case 36 -> sort(l, Collections.reverseOrder());
            case 37 -> first(l);
            case 38 -> last(l);
            case 39 -> l.getFirst();
            case 40 -> l.getLast();
            case 41 -> l.removeFirst();
            case 42 -> l.removeLast();
            case 43 -> change(l.iterator());
            case 44 -> clear(l.subList(1, 3));
            case 45 -> l.subList(1, 4).remove(1);
            case 46 -> add(l.subList(1, 4));
            case 47 -> l.subList(1, 4).addAll(List.of(6, 6));
            case 48 -> l.subList(1, 4).indexOf(3);
            case 49 -> l.subList(0, 4).set(1, 9);
            case 50 -> l.subList(1, 4).subList(1, 2).get(0);
            case 51 -> l.subList(1, 4).equals(List.of(2, 3, 4));
            case 52 -> l.subList(1, 4).contains(4);
            case 53 -> sort(l.subList(1, 4), Collections.reverseOrder());
            case 54 -> l.subList(1, 4).toArray().length;
            case 55 -> l.reversed().get(1);
            case 56 -> l.reversed().toString();
            case 57 -> walk(l.reversed().iterator());
            case 58 -> l.reversed().add(5);
            case 59 -> l.reversed().remove(0);
            case 60 -> l.reversed().indexOf(2);
            case 61 -> sorted(l);
            case 62 -> Collections.max(l);
            case 63 -> Collections.min(l);
            case 64 -> reverse(l);
            case 65 -> swap(l);
            case 66 -> fill(l);
            case 67 -> Collections.frequency(l, 3);
            case 68 -> Collections.addAll(l, 8, 9);
            case 69 -> Collections.binarySearch(l, 4);
            case 70 -> Collections.unmodifiableList(l).toString();
            case 71 -> Collections.unmodifiableList(l).get(1);
            case 72 -> new ArrayList<>(l).size();
            case 73 -> new LinkedList<>(l).size();
            case 74 -> List.copyOf(l).size();
            case 75 -> loop(l);
            case 76 -> String.valueOf(l).length();
            case 77 -> removeAll(l);
            case 78 -> l.removeLast();
            case 79 -> rotate(l);
            case 80 -> l.equals(l);
            case 81 -> l.elementAt(2);
            case 82 -> l.firstElement();
            case 83 -> l.lastElement();
            case 84 -> { l.addElement(9); yield 0; }
            case 85 -> { l.insertElementAt(9, 1); yield 0; }
            case 86 -> l.removeElement(3);
            case 87 -> { l.removeElementAt(1); yield 0; }
            case 88 -> { l.removeAllElements(); yield 0; }
            case 89 -> { l.setElementAt(9, 1); yield 0; }
            case 90 -> walk(l.elements().asIterator());
            case 91 -> l.capacity();
            case 92 -> l.removeIf(x -> x > 3);
            case 93 -> { l.forEach(x -> log("" + x)); yield 0; }
            case 94 -> l.push(9);
            case 95 -> l.pop();
            case 96 -> l.peek();
            case 97 -> l.empty();
            case 98 -> l.search(3);
            default -> 0;
        };
    }
    static void testOwnStack(int k) {
        OwnStack<Integer> l = new OwnStack<>();
        on = false;
        for (int i = 1; i <= 5; i++) l.add(i);
        on = true;
        Object r;
        try {
            r = useOwnStack(l, k);
            r = r == null || r instanceof Comparator ? "" + (r == null) : r instanceof Iterable || r instanceof Map ? "" + r : r;
        } catch (RuntimeException e) {
            r = e;
        }
        on = false;
        System.out.println("OwnStack " + k + " = " + r + " " + l);
    }
    public static void main(String[] args) {
        for (int k = 0; k < 125; k++) {
            if (k < 85) testOwnHashMap(k);
            if (k < 106) testOwnLinkedMap(k);
            if (k < 125) testOwnTreeMap(k);
            if (k < 38) testOwnHashSet(k);
            if (k < 48) testOwnLinkedSet(k);
            if (k < 67) testOwnTreeSet(k);
            if (k < 63) testOwnDeque(k);
            if (k < 42) testOwnQueue(k);
            if (k < 94) testOwnVector(k);
            if (k < 99) testOwnStack(k);
        }
    }
}
