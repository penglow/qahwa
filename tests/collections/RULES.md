# Rules for collections

Public members from the Java 25 API documentation of `SequencedMap`, `SequencedSet`, `SortedMap`, `NavigableMap`, `SortedSet`, `NavigableSet`, `LinkedHashMap`, `LinkedHashSet`, `TreeMap`, `TreeSet`, `ArrayDeque`, `AbstractQueue`, `PriorityQueue`, `Stack`, the listed methods of `Vector`, and the listed methods of `Collections`. "Tests" names programs in `tests/collections`; a blank gap cell means a program calls the member. Overloads are listed on their own rows. Serialization is not tested. `LinkedHashMap.removeEldestEntry` is protected, listed here because the task asks for it; the other protected members (`AbstractQueue()`, `AbstractCollection()`, `Vector` capacity constructors and so on) are not public members and are not listed. Only the listed `Vector` methods are in scope; all other `Vector` public methods and constructors are a named gap. `spliterator`, `stream` and `parallelStream` are gaps because tests may not use them.

| Class | Member | Tests | Gap |
|---|---|---|---|
| `SequencedMap` | `firstEntry()` | SequencedInterfaces, LinkedHashMapOrder, TreeMapSequenced | |
| `SequencedMap` | `lastEntry()` | SequencedInterfaces, LinkedHashMapOrder, TreeMapSequenced | |
| `SequencedMap` | `pollFirstEntry()` | SequencedInterfaces, LinkedHashMapOrder, TreeMapSequenced | |
| `SequencedMap` | `pollLastEntry()` | SequencedInterfaces, LinkedHashMapOrder, TreeMapSequenced | |
| `SequencedMap` | `putFirst(K,V)` | SequencedInterfaces, LinkedHashMapOrder, TreeMapSequenced | |
| `SequencedMap` | `putLast(K,V)` | SequencedInterfaces, LinkedHashMapOrder, TreeMapSequenced | |
| `SequencedMap` | `reversed()` | SequencedInterfaces, LinkedHashMapOrder, TreeMapSequenced | |
| `SequencedMap` | `sequencedKeySet()` | SequencedInterfaces, LinkedHashMapOrder, TreeMapSequenced | |
| `SequencedMap` | `sequencedValues()` | SequencedInterfaces, LinkedHashMapOrder, TreeMapSequenced | |
| `SequencedMap` | `sequencedEntrySet()` | SequencedInterfaces, LinkedHashMapOrder, TreeMapSequenced | |
| `SequencedMap` (inherited `Map`) | `size()` | SequencedInterfaces | |
| `SequencedMap` (inherited `Map`) | `isEmpty()` | SequencedInterfaces | |
| `SequencedMap` (inherited `Map`) | `containsKey(Object)` | SequencedInterfaces | |
| `SequencedMap` (inherited `Map`) | `containsValue(Object)` | SequencedInterfaces | |
| `SequencedMap` (inherited `Map`) | `get(Object)` | SequencedInterfaces | |
| `SequencedMap` (inherited `Map`) | `put(K,V)` | SequencedInterfaces | |
| `SequencedMap` (inherited `Map`) | `remove(Object)` | SequencedInterfaces | |
| `SequencedMap` (inherited `Map`) | `putAll(Map)` | SequencedInterfaces | |
| `SequencedMap` (inherited `Map`) | `clear()` | SequencedInterfaces | |
| `SequencedMap` (inherited `Map`) | `keySet()` | SequencedInterfaces | |
| `SequencedMap` (inherited `Map`) | `values()` | SequencedInterfaces | |
| `SequencedMap` (inherited `Map`) | `entrySet()` | SequencedInterfaces | |
| `SequencedMap` (inherited `Map`) | `equals(Object)` | SequencedInterfaces | |
| `SequencedMap` (inherited `Map`) | `hashCode()` | SequencedInterfaces | |
| `SequencedMap` (inherited `Map`) | `getOrDefault(Object,V)` | SequencedInterfaces | |
| `SequencedMap` (inherited `Map`) | `forEach(BiConsumer)` | SequencedInterfaces | |
| `SequencedMap` (inherited `Map`) | `replaceAll(BiFunction)` | SequencedInterfaces | |
| `SequencedMap` (inherited `Map`) | `putIfAbsent(K,V)` | SequencedInterfaces | |
| `SequencedMap` (inherited `Map`) | `remove(Object,Object)` | SequencedInterfaces | |
| `SequencedMap` (inherited `Map`) | `replace(K,V)` | SequencedInterfaces | |
| `SequencedMap` (inherited `Map`) | `replace(K,V,V)` | SequencedInterfaces | |
| `SequencedMap` (inherited `Map`) | `computeIfAbsent(K,Function)` | SequencedInterfaces | |
| `SequencedMap` (inherited `Map`) | `computeIfPresent(K,BiFunction)` | SequencedInterfaces | |
| `SequencedMap` (inherited `Map`) | `compute(K,BiFunction)` | SequencedInterfaces | |
| `SequencedMap` (inherited `Map`) | `merge(K,V,BiFunction)` | SequencedInterfaces | |
| `SequencedSet` | `reversed()` | SequencedInterfaces, LinkedHashSetSequenced, TreeSetSequenced | |
| `SequencedSet` (inherited `SequencedCollection`) | `addFirst(E)` | SequencedInterfaces, LinkedHashSetSequenced, TreeSetBasics | |
| `SequencedSet` (inherited `SequencedCollection`) | `addLast(E)` | SequencedInterfaces, LinkedHashSetSequenced, TreeSetBasics | |
| `SequencedSet` (inherited `SequencedCollection`) | `getFirst()` | SequencedInterfaces, LinkedHashSetSequenced, TreeSetSequenced | |
| `SequencedSet` (inherited `SequencedCollection`) | `getLast()` | SequencedInterfaces, LinkedHashSetSequenced, TreeSetSequenced | |
| `SequencedSet` (inherited `SequencedCollection`) | `removeFirst()` | SequencedInterfaces, LinkedHashSetSequenced, TreeSetSequenced | |
| `SequencedSet` (inherited `SequencedCollection`) | `removeLast()` | SequencedInterfaces, LinkedHashSetSequenced, TreeSetSequenced | |
| `SequencedSet` (inherited `Set`) | `size()` | SequencedInterfaces, LinkedHashSetBasics, TreeSetBasics | |
| `SequencedSet` (inherited `Set`) | `isEmpty()` | SequencedInterfaces, LinkedHashSetBasics, TreeSetBasics | |
| `SequencedSet` (inherited `Set`) | `contains(Object)` | SequencedInterfaces, LinkedHashSetBasics, TreeSetBasics | |
| `SequencedSet` (inherited `Set`) | `iterator()` | SequencedInterfaces, LinkedHashSetBasics, TreeSetBasics | |
| `SequencedSet` (inherited `Set`) | `toArray()` | SequencedInterfaces, LinkedHashSetBasics, TreeSetBasics | |
| `SequencedSet` (inherited `Set`) | `toArray(T[])` | SequencedInterfaces, LinkedHashSetBasics, TreeSetBasics | |
| `SequencedSet` (inherited `Set`) | `toArray(IntFunction)` | SequencedInterfaces, LinkedHashSetBasics, TreeSetBasics | |
| `SequencedSet` (inherited `Set`) | `containsAll(Collection)` | SequencedInterfaces, LinkedHashSetBasics, TreeSetBasics | |
| `SequencedSet` (inherited `Set`) | `addAll(Collection)` | SequencedInterfaces, LinkedHashSetBasics, TreeSetBasics | |
| `SequencedSet` (inherited `Set`) | `removeAll(Collection)` | SequencedInterfaces, LinkedHashSetBasics, TreeSetBasics | |
| `SequencedSet` (inherited `Set`) | `retainAll(Collection)` | SequencedInterfaces, LinkedHashSetBasics, TreeSetBasics | |
| `SequencedSet` (inherited `Set`) | `clear()` | SequencedInterfaces, LinkedHashSetBasics, TreeSetBasics | |
| `SequencedSet` (inherited `Set`) | `add(E)` | SequencedInterfaces, LinkedHashSetBasics, TreeSetBasics | |
| `SequencedSet` (inherited `Set`) | `remove(Object)` | SequencedInterfaces, LinkedHashSetBasics, TreeSetBasics | |
| `SequencedSet` (inherited `Set`) | `equals(Object)` | SequencedInterfaces, LinkedHashSetBasics, TreeSetBasics | |
| `SequencedSet` (inherited `Set`) | `hashCode()` | SequencedInterfaces, LinkedHashSetBasics, TreeSetBasics | |
| `SequencedSet` (inherited `Collection`) | `removeIf(Predicate)` | SequencedInterfaces, LinkedHashSetBasics, TreeSetBasics | |
| `SequencedSet` (inherited `Collection`) | `forEach(Consumer)` | SequencedInterfaces, LinkedHashSetBasics, TreeSetBasics | |
| `SequencedSet` (inherited `Collection`) | `spliterator()` | | gap: `spliterator` is not allowed in tests |
| `SequencedSet` (inherited `Collection`) | `stream()`, `parallelStream()` | | gap: streams are not allowed in tests |
| `SortedMap` | `comparator()` | SortedMapBasics | |
| `SortedMap` | `subMap(K,K)` | SortedMapBasics | |
| `SortedMap` | `headMap(K)` | SortedMapBasics | |
| `SortedMap` | `tailMap(K)` | SortedMapBasics | |
| `SortedMap` | `firstKey()` | SortedMapBasics | |
| `SortedMap` | `lastKey()` | SortedMapBasics | |
| `SortedMap` (inherited `SequencedMap`) | `firstEntry()` | SortedMapBasics | |
| `SortedMap` (inherited `SequencedMap`) | `lastEntry()` | SortedMapBasics | |
| `SortedMap` (inherited `SequencedMap`) | `pollFirstEntry()` | SortedMapBasics | |
| `SortedMap` (inherited `SequencedMap`) | `pollLastEntry()` | SortedMapBasics | |
| `SortedMap` (inherited `SequencedMap`) | `putFirst(K,V)` | SortedMapBasics | |
| `SortedMap` (inherited `SequencedMap`) | `putLast(K,V)` | SortedMapBasics | |
| `SortedMap` (inherited `SequencedMap`) | `reversed()` | SortedMapBasics | |
| `SortedMap` (inherited `SequencedMap`) | `sequencedKeySet()` | SortedMapBasics | |
| `SortedMap` (inherited `SequencedMap`) | `sequencedValues()` | SortedMapBasics | |
| `SortedMap` (inherited `SequencedMap`) | `sequencedEntrySet()` | SortedMapBasics | |
| `SortedMap` (inherited `Map`) | `size()`, `isEmpty()` | SortedMapBasics | |
| `SortedMap` (inherited `Map`) | `containsKey(Object)`, `containsValue(Object)` | SortedMapBasics | |
| `SortedMap` (inherited `Map`) | `get(Object)`, `getOrDefault(Object,V)` | SortedMapBasics | |
| `SortedMap` (inherited `Map`) | `put(K,V)`, `putAll(Map)` | SortedMapBasics | |
| `SortedMap` (inherited `Map`) | `remove(Object)`, `remove(Object,Object)` | SortedMapBasics | |
| `SortedMap` (inherited `Map`) | `clear()` | SortedMapBasics | |
| `SortedMap` (inherited `Map`) | `keySet()`, `values()`, `entrySet()` | SortedMapBasics | |
| `SortedMap` (inherited `Map`) | `equals(Object)`, `hashCode()` | SortedMapBasics | |
| `SortedMap` (inherited `Map`) | `putIfAbsent(K,V)` | SortedMapBasics | |
| `SortedMap` (inherited `Map`) | `replace(K,V)`, `replace(K,V,V)` | SortedMapBasics | |
| `SortedMap` (inherited `Map`) | `computeIfAbsent(K,Function)`, `computeIfPresent(K,BiFunction)` | SortedMapBasics | |
| `SortedMap` (inherited `Map`) | `compute(K,BiFunction)`, `merge(K,V,BiFunction)` | SortedMapBasics | |
| `SortedMap` (inherited `Map`) | `forEach(BiConsumer)`, `replaceAll(BiFunction)` | SortedMapBasics | |
| `NavigableMap` | `descendingMap()` | NavigableMapBasics, TreeMapViews | |
| `NavigableMap` | `subMap(K,boolean,K,boolean)` | NavigableMapBasics, TreeMapViews | |
| `NavigableMap` | `headMap(K,boolean)` | NavigableMapBasics, TreeMapViews | |
| `NavigableMap` | `tailMap(K,boolean)` | NavigableMapBasics, TreeMapViews | |
| `NavigableMap` | `ceilingKey(K)` | NavigableMapBasics, TreeMapLimits | |
| `NavigableMap` | `higherKey(K)` | NavigableMapBasics, TreeMapLimits | |
| `NavigableMap` | `lowerKey(K)` | NavigableMapBasics, TreeMapLimits | |
| `NavigableMap` | `floorKey(K)` | NavigableMapBasics, TreeMapLimits | |
| `NavigableMap` | `ceilingEntry(K)` | NavigableMapBasics, TreeMapEntries | |
| `NavigableMap` | `higherEntry(K)` | NavigableMapBasics, TreeMapEntries | |
| `NavigableMap` | `lowerEntry(K)` | NavigableMapBasics, TreeMapEntries | |
| `NavigableMap` | `floorEntry(K)` | NavigableMapBasics, TreeMapEntries | |
| `NavigableMap` | `firstEntry()` | NavigableMapBasics, TreeMapEntries | |
| `NavigableMap` | `lastEntry()` | NavigableMapBasics, TreeMapEntries | |
| `NavigableMap` | `pollFirstEntry()` | NavigableMapBasics, TreeMapEntries | |
| `NavigableMap` | `pollLastEntry()` | NavigableMapBasics, TreeMapEntries | |
| `NavigableMap` | `descendingKeySet()` | NavigableMapBasics, TreeMapViews | |
| `NavigableMap` | `navigableKeySet()` | NavigableMapBasics, TreeMapViews | |
| `NavigableMap` (inherited `SortedMap`) | `comparator()`, `subMap(K,K)`, `headMap(K)`, `tailMap(K)`, `firstKey()`, `lastKey()` | NavigableMapBasics, SortedMapBasics | |
| `NavigableMap` (inherited `SequencedMap`) | `putFirst(K,V)`, `putLast(K,V)`, `reversed()` | NavigableMapBasics, TreeMapSequenced | |
| `NavigableMap` (inherited `SequencedMap`) | `sequencedKeySet()`, `sequencedValues()`, `sequencedEntrySet()` | NavigableMapBasics, TreeMapSequenced | |
| `NavigableMap` (inherited `Map`) | `size()`, `isEmpty()`, `containsKey(Object)`, `containsValue(Object)`, `get(Object)` | TreeMapBasics, SortedMapBasics | |
| `NavigableMap` (inherited `Map`) | `put(K,V)`, `putAll(Map)`, `remove(Object)`, `remove(Object,Object)`, `clear()` | TreeMapBasics, SortedMapBasics | |
| `NavigableMap` (inherited `Map`) | `keySet()`, `values()`, `entrySet()`, `equals(Object)`, `hashCode()` | TreeMapBasics | |
| `NavigableMap` (inherited `Map`) | `getOrDefault(Object,V)`, `putIfAbsent(K,V)`, `replace(K,V)`, `replace(K,V,V)` | TreeMapBasics | |
| `NavigableMap` (inherited `Map`) | `replaceAll(BiFunction)`, `computeIfAbsent(K,Function)`, `computeIfPresent(K,BiFunction)`, `compute(K,BiFunction)`, `merge(K,V,BiFunction)`, `forEach(BiConsumer)` | TreeMapBasics | |
| `SortedSet` | `comparator()` | TreeSetBasics, TreeSetNavigation | |
| `SortedSet` | `subSet(E,E)` | TreeSetBasics, TreeSetViews | |
| `SortedSet` | `headSet(E)` | TreeSetBasics, TreeSetViews | |
| `SortedSet` | `tailSet(E)` | TreeSetBasics, TreeSetViews | |
| `SortedSet` | `first()` | TreeSetBasics, TreeSetNavigation | |
| `SortedSet` | `last()` | TreeSetBasics, TreeSetNavigation | |
| `SortedSet` (inherited `SequencedSet`) | `reversed()` | TreeSetBasics, TreeSetSequenced | |
| `SortedSet` (inherited `SequencedSet`) | `addFirst(E)`, `addLast(E)` | TreeSetBasics, TreeSetSequenced | |
| `SortedSet` (inherited `SequencedSet`) | `getFirst()`, `getLast()` | TreeSetBasics, TreeSetSequenced | |
| `SortedSet` (inherited `SequencedSet`) | `removeFirst()`, `removeLast()` | TreeSetBasics, TreeSetSequenced | |
| `SortedSet` (inherited `Set`) | `size()`, `isEmpty()`, `contains(Object)`, `iterator()`, `toArray()` | TreeSetBasics | |
| `SortedSet` (inherited `Set`) | `toArray(T[])`, `toArray(IntFunction)`, `containsAll(Collection)`, `addAll(Collection)` | TreeSetBasics | |
| `SortedSet` (inherited `Set`) | `add(E)`, `remove(Object)`, `clear()`, `removeAll(Collection)`, `retainAll(Collection)` | TreeSetBasics | |
| `SortedSet` (inherited `Set`) | `equals(Object)`, `hashCode()`, `removeIf(Predicate)` | TreeSetBasics | |
| `SortedSet` (inherited `Collection`) | `forEach(Consumer)` | TreeSetBasics, SequencedInterfaces | |
| `SortedSet` (inherited `Collection`) | `spliterator()` | | gap: `spliterator` is not allowed in tests |
| `SortedSet` (inherited `Collection`) | `stream()`, `parallelStream()` | | gap: streams are not allowed in tests |
| `NavigableSet` | `lower(E)` | TreeSetNavigation | |
| `NavigableSet` | `floor(E)` | TreeSetNavigation | |
| `NavigableSet` | `ceiling(E)` | TreeSetNavigation | |
| `NavigableSet` | `higher(E)` | TreeSetNavigation | |
| `NavigableSet` | `pollFirst()` | TreeSetNavigation, TreeSetSequenced | |
| `NavigableSet` | `pollLast()` | TreeSetNavigation, TreeSetSequenced | |
| `NavigableSet` | `descendingIterator()` | TreeSetNavigation, TreeSetViews | |
| `NavigableSet` | `descendingSet()` | TreeSetNavigation, TreeSetViews | |
| `NavigableSet` | `subSet(E,boolean,E,boolean)` | TreeSetNavigation, TreeSetViews | |
| `NavigableSet` | `headSet(E,boolean)` | TreeSetNavigation, TreeSetViews | |
| `NavigableSet` | `tailSet(E,boolean)` | TreeSetNavigation, TreeSetViews | |
| `NavigableSet` (inherited `SortedSet`) | `comparator()`, `subSet(E,E)`, `headSet(E)`, `tailSet(E)`, `first()`, `last()` | TreeSetNavigation | |
| `NavigableSet` (inherited `SequencedSet`) | `reversed()`, `addFirst(E)`, `addLast(E)`, `getFirst()`, `getLast()`, `removeFirst()`, `removeLast()` | TreeSetSequenced, TreeSetBasics | |
| `NavigableSet` (inherited `Set`) | `size()`, `isEmpty()`, `contains(Object)`, `iterator()`, `toArray()`, `toArray(T[])`, `toArray(IntFunction)` | TreeSetBasics | |
| `NavigableSet` (inherited `Set`) | `containsAll(Collection)`, `addAll(Collection)`, `add(E)`, `remove(Object)`, `removeAll(Collection)`, `retainAll(Collection)`, `clear()` | TreeSetBasics | |
| `NavigableSet` (inherited `Set`) | `equals(Object)`, `hashCode()`, `removeIf(Predicate)`, `forEach(Consumer)` | TreeSetBasics, SequencedInterfaces | |
| `NavigableSet` (inherited `Collection`) | `spliterator()` | | gap: `spliterator` is not allowed in tests |
| `NavigableSet` (inherited `Collection`) | `stream()`, `parallelStream()` | | gap: streams are not allowed in tests |
| `LinkedHashMap` | `LinkedHashMap()` | LinkedHashMapBasics | |
| `LinkedHashMap` | `LinkedHashMap(int)` | LinkedHashMapBasics | |
| `LinkedHashMap` | `LinkedHashMap(int,float)` | LinkedHashMapBasics | |
| `LinkedHashMap` | `LinkedHashMap(int,float,boolean)` | LinkedHashMapOrder, LinkedHashMapLru | |
| `LinkedHashMap` | `LinkedHashMap(Map)` | LinkedHashMapBasics, LinkedHashMapLru | |
| `LinkedHashMap` | `size()` | LinkedHashMapBasics, LinkedHashMapLru | |
| `LinkedHashMap` | `isEmpty()` | LinkedHashMapBasics | |
| `LinkedHashMap` | `get(Object)` | LinkedHashMapBasics, LinkedHashMapOrder, LinkedHashMapLru | |
| `LinkedHashMap` | `getOrDefault(Object,V)` | LinkedHashMapBasics | |
| `LinkedHashMap` | `put(K,V)` | LinkedHashMapBasics, LinkedHashMapOrder, LinkedHashMapLru | |
| `LinkedHashMap` | `putAll(Map)` | LinkedHashMapBasics | |
| `LinkedHashMap` | `putFirst(K,V)` | LinkedHashMapOrder | |
| `LinkedHashMap` | `putLast(K,V)` | LinkedHashMapOrder | |
| `LinkedHashMap` | `remove(Object)` | LinkedHashMapBasics, LinkedHashMapLru | |
| `LinkedHashMap` | `remove(Object,Object)` | LinkedHashMapBasics | |
| `LinkedHashMap` | `clear()` | LinkedHashMapBasics | |
| `LinkedHashMap` | `containsKey(Object)` | LinkedHashMapBasics | |
| `LinkedHashMap` | `containsValue(Object)` | LinkedHashMapBasics | |
| `LinkedHashMap` | `putIfAbsent(K,V)` | LinkedHashMapBasics, LinkedHashMapOrder | |
| `LinkedHashMap` | `replace(K,V)` | LinkedHashMapBasics | |
| `LinkedHashMap` | `replace(K,V,V)` | LinkedHashMapBasics | |
| `LinkedHashMap` | `replaceAll(BiFunction)` | LinkedHashMapBasics | |
| `LinkedHashMap` | `computeIfAbsent(K,Function)` | LinkedHashMapBasics | |
| `LinkedHashMap` | `computeIfPresent(K,BiFunction)` | LinkedHashMapBasics, LinkedHashMapOrder | |
| `LinkedHashMap` | `compute(K,BiFunction)` | LinkedHashMapBasics, LinkedHashMapOrder | |
| `LinkedHashMap` | `merge(K,V,BiFunction)` | LinkedHashMapBasics | |
| `LinkedHashMap` | `forEach(BiConsumer)` | LinkedHashMapBasics | |
| `LinkedHashMap` | `keySet()` | LinkedHashMapBasics | |
| `LinkedHashMap` | `values()` | LinkedHashMapBasics | |
| `LinkedHashMap` | `entrySet()` | LinkedHashMapBasics | |
| `LinkedHashMap` | `firstEntry()` | LinkedHashMapOrder | |
| `LinkedHashMap` | `lastEntry()` | LinkedHashMapOrder | |
| `LinkedHashMap` | `pollFirstEntry()` | LinkedHashMapOrder | |
| `LinkedHashMap` | `pollLastEntry()` | LinkedHashMapOrder | |
| `LinkedHashMap` | `reversed()` | LinkedHashMapOrder | |
| `LinkedHashMap` | `sequencedKeySet()` | LinkedHashMapOrder | |
| `LinkedHashMap` | `sequencedValues()` | LinkedHashMapOrder | |
| `LinkedHashMap` | `sequencedEntrySet()` | LinkedHashMapOrder | |
| `LinkedHashMap` | `removeEldestEntry(Map.Entry)` (protected) | LinkedHashMapLru | |
| `LinkedHashMap` | `clone()` | LinkedHashMapBasics | |
| `LinkedHashMap` | `newLinkedHashMap(int)` | LinkedHashMapBasics | |
| `LinkedHashMap` | `equals(Object)` | LinkedHashMapBasics | |
| `LinkedHashMap` | `hashCode()` | LinkedHashMapBasics | |
| `LinkedHashMap` | `toString()` | LinkedHashMapBasics | |
| `LinkedHashMap` (views) | `spliterator()`, `stream()`, `parallelStream()` on views | | gap: excluded and not allowed in tests |
| `LinkedHashSet` | `LinkedHashSet()` | LinkedHashSetBasics | |
| `LinkedHashSet` | `LinkedHashSet(Collection)` | LinkedHashSetBasics | |
| `LinkedHashSet` | `LinkedHashSet(int)` | LinkedHashSetBasics | |
| `LinkedHashSet` | `LinkedHashSet(int,float)` | LinkedHashSetBasics | |
| `LinkedHashSet` | `newLinkedHashSet(int)` | LinkedHashSetBasics | |
| `LinkedHashSet` | `add(E)` | LinkedHashSetBasics, LinkedHashSetSequenced | |
| `LinkedHashSet` | `remove(Object)` | LinkedHashSetBasics, LinkedHashSetSequenced | |
| `LinkedHashSet` | `contains(Object)` | LinkedHashSetBasics | |
| `LinkedHashSet` | `size()` | LinkedHashSetBasics | |
| `LinkedHashSet` | `isEmpty()` | LinkedHashSetBasics | |
| `LinkedHashSet` | `clear()` | LinkedHashSetBasics | |
| `LinkedHashSet` | `iterator()` | LinkedHashSetBasics | |
| `LinkedHashSet` | `toArray()` | LinkedHashSetBasics | |
| `LinkedHashSet` | `toArray(T[])` | LinkedHashSetBasics | |
| `LinkedHashSet` | `toArray(IntFunction)` | LinkedHashSetBasics | |
| `LinkedHashSet` | `containsAll(Collection)` | LinkedHashSetBasics | |
| `LinkedHashSet` | `addAll(Collection)` | LinkedHashSetBasics | |
| `LinkedHashSet` | `retainAll(Collection)` | LinkedHashSetBasics | |
| `LinkedHashSet` | `removeAll(Collection)` | LinkedHashSetBasics | |
| `LinkedHashSet` | `removeIf(Predicate)` | LinkedHashSetBasics, SequencedInterfaces | |
| `LinkedHashSet` | `forEach(Consumer)` | LinkedHashSetBasics, SequencedInterfaces | |
| `LinkedHashSet` | `addFirst(E)` | LinkedHashSetSequenced, SequencedInterfaces | |
| `LinkedHashSet` | `addLast(E)` | LinkedHashSetSequenced, SequencedInterfaces | |
| `LinkedHashSet` | `getFirst()` | LinkedHashSetSequenced, SequencedInterfaces | |
| `LinkedHashSet` | `getLast()` | LinkedHashSetSequenced, SequencedInterfaces | |
| `LinkedHashSet` | `removeFirst()` | LinkedHashSetSequenced, SequencedInterfaces | |
| `LinkedHashSet` | `removeLast()` | LinkedHashSetSequenced, SequencedInterfaces | |
| `LinkedHashSet` | `reversed()` | LinkedHashSetSequenced, SequencedInterfaces | |
| `LinkedHashSet` | `equals(Object)` | LinkedHashSetBasics | |
| `LinkedHashSet` | `hashCode()` | LinkedHashSetBasics | |
| `LinkedHashSet` | `toString()` | LinkedHashSetBasics | |
| `LinkedHashSet` | `clone()` | LinkedHashSetBasics | |
| `LinkedHashSet` | `spliterator()` | | gap: `spliterator` is not allowed in tests |
| `LinkedHashSet` | `stream()`, `parallelStream()` | | gap: streams are not allowed in tests |
| `TreeMap` | `TreeMap()` | TreeMapBasics | |
| `TreeMap` | `TreeMap(Comparator)` | TreeMapBasics | |
| `TreeMap` | `TreeMap(Map)` | TreeMapBasics | |
| `TreeMap` | `TreeMap(SortedMap)` | TreeMapBasics | |
| `TreeMap` | `size()` | TreeMapBasics | |
| `TreeMap` | `isEmpty()` | TreeMapBasics | |
| `TreeMap` | `containsKey(Object)` | TreeMapBasics, TreeMapViews | |
| `TreeMap` | `containsValue(Object)` | TreeMapBasics | |
| `TreeMap` | `get(Object)` | TreeMapBasics, TreeMapViews | |
| `TreeMap` | `put(K,V)` | TreeMapBasics, TreeMapViews, TreeMapComparatorLog | |
| `TreeMap` | `putAll(Map)` | TreeMapBasics | |
| `TreeMap` | `remove(Object)` | TreeMapBasics, TreeMapViews | |
| `TreeMap` | `clear()` | TreeMapBasics, TreeMapViews | |
| `TreeMap` | `clone()` | TreeMapBasics | |
| `TreeMap` | `comparator()` | TreeMapBasics, NavigableMapBasics | |
| `TreeMap` | `firstKey()` | TreeMapBasics, NavigableMapBasics | |
| `TreeMap` | `lastKey()` | TreeMapBasics, NavigableMapBasics | |
| `TreeMap` | `firstEntry()` | TreeMapBasics, TreeMapEntries | |
| `TreeMap` | `lastEntry()` | TreeMapBasics, TreeMapEntries | |
| `TreeMap` | `pollFirstEntry()` | TreeMapEntries, TreeMapSequenced | |
| `TreeMap` | `pollLastEntry()` | TreeMapEntries, TreeMapSequenced | |
| `TreeMap` | `floorKey(K)` | NavigableMapBasics, TreeMapLimits | |
| `TreeMap` | `ceilingKey(K)` | NavigableMapBasics, TreeMapLimits | |
| `TreeMap` | `higherKey(K)` | NavigableMapBasics, TreeMapLimits | |
| `TreeMap` | `lowerKey(K)` | NavigableMapBasics, TreeMapLimits | |
| `TreeMap` | `floorEntry(K)` | TreeMapEntries, NavigableMapBasics | |
| `TreeMap` | `ceilingEntry(K)` | TreeMapEntries, NavigableMapBasics | |
| `TreeMap` | `higherEntry(K)` | TreeMapEntries, NavigableMapBasics | |
| `TreeMap` | `lowerEntry(K)` | TreeMapEntries, NavigableMapBasics | |
| `TreeMap` | `subMap(K,boolean,K,boolean)` | TreeMapViews, NavigableMapBasics | |
| `TreeMap` | `headMap(K,boolean)` | TreeMapViews, NavigableMapBasics | |
| `TreeMap` | `tailMap(K,boolean)` | TreeMapViews, NavigableMapBasics | |
| `TreeMap` | `subMap(K,K)` | TreeMapViews, NavigableMapBasics | |
| `TreeMap` | `headMap(K)` | TreeMapViews, NavigableMapBasics | |
| `TreeMap` | `tailMap(K)` | TreeMapViews, NavigableMapBasics | |
| `TreeMap` | `descendingMap()` | TreeMapViews, NavigableMapBasics | |
| `TreeMap` | `descendingKeySet()` | TreeMapViews, NavigableMapBasics | |
| `TreeMap` | `navigableKeySet()` | TreeMapViews, NavigableMapBasics | |
| `TreeMap` | `keySet()` | TreeMapBasics, TreeMapViews | |
| `TreeMap` | `values()` | TreeMapBasics, TreeMapViews | |
| `TreeMap` | `entrySet()` | TreeMapBasics, TreeMapViews, TreeMapEntries | |
| `TreeMap` | `putFirst(K,V)` | TreeMapSequenced, NavigableMapBasics | |
| `TreeMap` | `putLast(K,V)` | TreeMapSequenced, NavigableMapBasics | |
| `TreeMap` | `reversed()` | TreeMapSequenced, NavigableMapBasics | |
| `TreeMap` | `sequencedKeySet()` | TreeMapSequenced, NavigableMapBasics | |
| `TreeMap` | `sequencedValues()` | TreeMapSequenced, NavigableMapBasics | |
| `TreeMap` | `sequencedEntrySet()` | TreeMapSequenced, NavigableMapBasics | |
| `TreeMap` | `getOrDefault(Object,V)` | TreeMapBasics | |
| `TreeMap` | `forEach(BiConsumer)` | TreeMapBasics | |
| `TreeMap` | `replaceAll(BiFunction)` | TreeMapBasics | |
| `TreeMap` | `putIfAbsent(K,V)` | TreeMapBasics | |
| `TreeMap` | `remove(Object,Object)` | TreeMapBasics | |
| `TreeMap` | `replace(K,V)` | TreeMapBasics | |
| `TreeMap` | `replace(K,V,V)` | TreeMapBasics | |
| `TreeMap` | `computeIfAbsent(K,Function)` | TreeMapBasics | |
| `TreeMap` | `computeIfPresent(K,BiFunction)` | TreeMapBasics | |
| `TreeMap` | `compute(K,BiFunction)` | TreeMapBasics | |
| `TreeMap` | `merge(K,V,BiFunction)` | TreeMapBasics | |
| `TreeMap` | `equals(Object)` | TreeMapBasics | |
| `TreeMap` | `hashCode()` | TreeMapBasics | |
| `TreeMap` | `toString()` | TreeMapBasics | |
| `TreeSet` | `TreeSet()` | TreeSetBasics | |
| `TreeSet` | `TreeSet(Comparator)` | TreeSetBasics | |
| `TreeSet` | `TreeSet(Collection)` | TreeSetBasics | |
| `TreeSet` | `TreeSet(SortedSet)` | TreeSetBasics | |
| `TreeSet` | `iterator()` | TreeSetBasics | |
| `TreeSet` | `descendingIterator()` | TreeSetViews, TreeSetNavigation | |
| `TreeSet` | `descendingSet()` | TreeSetViews, TreeSetNavigation | |
| `TreeSet` | `size()` | TreeSetBasics, TreeSetNavigation | |
| `TreeSet` | `isEmpty()` | TreeSetBasics, TreeSetNavigation | |
| `TreeSet` | `contains(Object)` | TreeSetBasics | |
| `TreeSet` | `add(E)` | TreeSetBasics, TreeSetViews | |
| `TreeSet` | `remove(Object)` | TreeSetBasics, TreeSetViews | |
| `TreeSet` | `clear()` | TreeSetBasics | |
| `TreeSet` | `addAll(Collection)` | TreeSetBasics | |
| `TreeSet` | `subSet(E,E)` | TreeSetBasics, TreeSetViews | |
| `TreeSet` | `headSet(E)` | TreeSetBasics, TreeSetViews | |
| `TreeSet` | `tailSet(E)` | TreeSetBasics, TreeSetViews | |
| `TreeSet` | `subSet(E,boolean,E,boolean)` | TreeSetViews, TreeSetNavigation | |
| `TreeSet` | `headSet(E,boolean)` | TreeSetViews, TreeSetNavigation | |
| `TreeSet` | `tailSet(E,boolean)` | TreeSetViews, TreeSetNavigation | |
| `TreeSet` | `comparator()` | TreeSetBasics, TreeSetNavigation | |
| `TreeSet` | `first()` | TreeSetBasics, TreeSetNavigation | |
| `TreeSet` | `last()` | TreeSetBasics, TreeSetNavigation | |
| `TreeSet` | `lower(E)` | TreeSetNavigation | |
| `TreeSet` | `floor(E)` | TreeSetNavigation | |
| `TreeSet` | `ceiling(E)` | TreeSetNavigation | |
| `TreeSet` | `higher(E)` | TreeSetNavigation | |
| `TreeSet` | `pollFirst()` | TreeSetNavigation, TreeSetSequenced | |
| `TreeSet` | `pollLast()` | TreeSetNavigation, TreeSetSequenced | |
| `TreeSet` | `clone()` | TreeSetBasics | |
| `TreeSet` | `addFirst(E)` | TreeSetSequenced, TreeSetBasics | |
| `TreeSet` | `addLast(E)` | TreeSetSequenced, TreeSetBasics | |
| `TreeSet` | `getFirst()` | TreeSetSequenced, TreeSetBasics | |
| `TreeSet` | `getLast()` | TreeSetSequenced, TreeSetBasics | |
| `TreeSet` | `removeFirst()` | TreeSetSequenced, TreeSetBasics | |
| `TreeSet` | `removeLast()` | TreeSetSequenced, TreeSetBasics | |
| `TreeSet` | `reversed()` | TreeSetSequenced, TreeSetBasics | |
| `TreeSet` | `toArray()` | TreeSetBasics | |
| `TreeSet` | `toArray(T[])` | TreeSetBasics | |
| `TreeSet` | `toArray(IntFunction)` | TreeSetBasics | |
| `TreeSet` | `containsAll(Collection)` | TreeSetBasics | |
| `TreeSet` | `retainAll(Collection)` | TreeSetBasics | |
| `TreeSet` | `removeAll(Collection)` | TreeSetBasics | |
| `TreeSet` | `removeIf(Predicate)` | TreeSetBasics | |
| `TreeSet` | `forEach(Consumer)` | TreeSetBasics | |
| `TreeSet` | `equals(Object)` | TreeSetBasics | |
| `TreeSet` | `hashCode()` | TreeSetBasics | |
| `TreeSet` | `toString()` | TreeSetBasics | |
| `TreeSet` | `spliterator()` | | gap: `spliterator` is not allowed in tests |
| `TreeSet` | `stream()`, `parallelStream()` | | gap: streams are not allowed in tests |
| `ArrayDeque` | `ArrayDeque()` | ArrayDequeBasics | |
| `ArrayDeque` | `ArrayDeque(int)` | ArrayDequeBasics | |
| `ArrayDeque` | `ArrayDeque(Collection)` | ArrayDequeBasics, ArrayDequeExtra | |
| `ArrayDeque` | `addFirst(E)` | ArrayDequeBasics | |
| `ArrayDeque` | `addLast(E)` | ArrayDequeBasics | |
| `ArrayDeque` | `offerFirst(E)` | ArrayDequeBasics | |
| `ArrayDeque` | `offerLast(E)` | ArrayDequeBasics | |
| `ArrayDeque` | `removeFirst()` | ArrayDequeBasics, ArrayDequeExtra | |
| `ArrayDeque` | `removeLast()` | ArrayDequeBasics, ArrayDequeExtra | |
| `ArrayDeque` | `pollFirst()` | ArrayDequeBasics, ArrayDequeExtra | |
| `ArrayDeque` | `pollLast()` | ArrayDequeBasics, ArrayDequeExtra | |
| `ArrayDeque` | `getFirst()` | ArrayDequeBasics, ArrayDequeExtra | |
| `ArrayDeque` | `getLast()` | ArrayDequeBasics, ArrayDequeExtra | |
| `ArrayDeque` | `peekFirst()` | ArrayDequeBasics | |
| `ArrayDeque` | `peekLast()` | ArrayDequeBasics | |
| `ArrayDeque` | `removeFirstOccurrence(Object)` | ArrayDequeExtra | |
| `ArrayDeque` | `removeLastOccurrence(Object)` | ArrayDequeExtra | |
| `ArrayDeque` | `add(E)` | ArrayDequeBasics | |
| `ArrayDeque` | `offer(E)` | ArrayDequeBasics | |
| `ArrayDeque` | `remove()` | ArrayDequeBasics, ArrayDequeExtra | |
| `ArrayDeque` | `poll()` | ArrayDequeBasics, ArrayDequeExtra | |
| `ArrayDeque` | `element()` | ArrayDequeBasics, ArrayDequeExtra | |
| `ArrayDeque` | `peek()` | ArrayDequeBasics, ArrayDequeExtra | |
| `ArrayDeque` | `push(E)` | ArrayDequeBasics, ArrayDequeExtra | |
| `ArrayDeque` | `pop()` | ArrayDequeBasics, ArrayDequeExtra | |
| `ArrayDeque` | `contains(Object)` | ArrayDequeBasics | |
| `ArrayDeque` | `remove(Object)` | ArrayDequeBasics | |
| `ArrayDeque` | `size()` | ArrayDequeBasics | |
| `ArrayDeque` | `isEmpty()` | ArrayDequeBasics | |
| `ArrayDeque` | `iterator()` | ArrayDequeBasics | |
| `ArrayDeque` | `descendingIterator()` | ArrayDequeBasics | |
| `ArrayDeque` | `clone()` | ArrayDequeBasics | |
| `ArrayDeque` | `clear()` | ArrayDequeBasics | |
| `ArrayDeque` | `toArray()` | ArrayDequeBasics | |
| `ArrayDeque` | `toArray(T[])` | ArrayDequeBasics | |
| `ArrayDeque` | `toArray(IntFunction)` | ArrayDequeBasics | |
| `ArrayDeque` | `reversed()` | ArrayDequeExtra | |
| `ArrayDeque` | `addAll(Collection)` | ArrayDequeBasics, ArrayDequeExtra | |
| `ArrayDeque` | `containsAll(Collection)` | ArrayDequeExtra | |
| `ArrayDeque` | `removeAll(Collection)` | ArrayDequeExtra | |
| `ArrayDeque` | `retainAll(Collection)` | ArrayDequeExtra | |
| `ArrayDeque` | `removeIf(Predicate)` | ArrayDequeBasics, ArrayDequeExtra | |
| `ArrayDeque` | `forEach(Consumer)` | ArrayDequeBasics | |
| `ArrayDeque` | `equals(Object)` | ArrayDequeBasics | |
| `ArrayDeque` | `hashCode()` | ArrayDequeBasics | |
| `ArrayDeque` | `toString()` | ArrayDequeBasics | |
| `ArrayDeque` | `spliterator()` | | gap: `spliterator` is not allowed in tests |
| `ArrayDeque` | `stream()`, `parallelStream()` | | gap: streams are not allowed in tests |
| `AbstractQueue` | `add(E)` | AbstractQueueOwn | |
| `AbstractQueue` | `remove()` | AbstractQueueOwn | |
| `AbstractQueue` | `element()` | AbstractQueueOwn | |
| `AbstractQueue` | `clear()` | AbstractQueueOwn | |
| `AbstractQueue` | `addAll(Collection)` | AbstractQueueOwn | |
| `AbstractQueue` (inherited `Queue`/`AbstractCollection`) | `offer(E)`, `poll()`, `peek()` | AbstractQueueOwn | |
| `AbstractQueue` (inherited `Collection`) | `size()`, `isEmpty()`, `iterator()`, `contains(Object)`, `remove(Object)` | AbstractQueueOwn | |
| `AbstractQueue` (inherited `Collection`) | `containsAll(Collection)`, `removeAll(Collection)`, `retainAll(Collection)` | AbstractQueueOwn | |
| `AbstractQueue` (inherited `Collection`) | `toArray()`, `toArray(T[])`, `toArray(IntFunction)`, `removeIf(Predicate)`, `forEach(Consumer)` | AbstractQueueOwn | |
| `AbstractQueue` (inherited `Object`/`AbstractCollection`) | `toString()`, `equals(Object)`, `hashCode()` | AbstractQueueOwn | |
| `AbstractQueue` (inherited `Collection`) | `spliterator()`, `stream()`, `parallelStream()` | | gap: not allowed in tests |
| `PriorityQueue` | `PriorityQueue()` | PriorityQueueBasics | |
| `PriorityQueue` | `PriorityQueue(int)` | PriorityQueueBasics | |
| `PriorityQueue` | `PriorityQueue(int,Comparator)` | PriorityQueueBasics | |
| `PriorityQueue` | `PriorityQueue(Comparator)` | PriorityQueueBasics | |
| `PriorityQueue` | `PriorityQueue(Collection)` | PriorityQueueBasics | |
| `PriorityQueue` | `PriorityQueue(PriorityQueue)` | PriorityQueueBasics | |
| `PriorityQueue` | `PriorityQueue(SortedSet)` | PriorityQueueBasics | |
| `PriorityQueue` | `add(E)` | PriorityQueueBasics, PriorityQueueRemove | |
| `PriorityQueue` | `offer(E)` | PriorityQueueBasics, PriorityQueueRemove, PriorityQueueComparators | |
| `PriorityQueue` | `peek()` | PriorityQueueBasics, PriorityQueueRemove | |
| `PriorityQueue` | `poll()` | PriorityQueueBasics, PriorityQueueRemove, PriorityQueueComparators | |
| `PriorityQueue` | `remove()` | PriorityQueueBasics, PriorityQueueRemove | |
| `PriorityQueue` | `remove(Object)` | PriorityQueueBasics, PriorityQueueRemove, PriorityQueueComparators | |
| `PriorityQueue` | `contains(Object)` | PriorityQueueBasics, PriorityQueueRemove | |
| `PriorityQueue` | `size()` | PriorityQueueBasics, PriorityQueueRemove | |
| `PriorityQueue` | `isEmpty()` | PriorityQueueBasics, PriorityQueueRemove | |
| `PriorityQueue` | `clear()` | PriorityQueueBasics, PriorityQueueRemove | |
| `PriorityQueue` | `iterator()` | PriorityQueueBasics, PriorityQueueRemove | |
| `PriorityQueue` | `toArray()` | PriorityQueueBasics | |
| `PriorityQueue` | `toArray(T[])` | PriorityQueueBasics | |
| `PriorityQueue` | `comparator()` | PriorityQueueBasics | |
| `PriorityQueue` | `toArray(IntFunction)` | PriorityQueueBasics | |
| `PriorityQueue` | `addAll(Collection)` | PriorityQueueBasics | |
| `PriorityQueue` | `containsAll(Collection)` | PriorityQueueBasics | |
| `PriorityQueue` | `removeAll(Collection)` | PriorityQueueBasics, PriorityQueueRemove | |
| `PriorityQueue` | `retainAll(Collection)` | PriorityQueueBasics, PriorityQueueRemove | |
| `PriorityQueue` | `removeIf(Predicate)` | PriorityQueueBasics, PriorityQueueRemove | |
| `PriorityQueue` | `forEach(Consumer)` | PriorityQueueBasics | |
| `PriorityQueue` | `equals(Object)` | PriorityQueueBasics | |
| `PriorityQueue` | `hashCode()` | PriorityQueueBasics | |
| `PriorityQueue` | `toString()` | PriorityQueueBasics | |
| `PriorityQueue` | `spliterator()` | | gap: `spliterator` is not allowed in tests |
| `PriorityQueue` | `stream()`, `parallelStream()` | | gap: streams are not allowed in tests |
| `Stack` | `Stack()` | StackBasics | |
| `Stack` | `push(E)` | StackBasics | |
| `Stack` | `pop()` | StackBasics | |
| `Stack` | `peek()` | StackBasics | |
| `Stack` | `empty()` | StackBasics | |
| `Stack` | `search(Object)` | StackBasics | |
| `Stack` (inherited `Vector`) | `size()`, `isEmpty()`, `firstElement()`, `lastElement()`, `contains(Object)`, `clear()`, `iterator()`, for-each | StackBasics, VectorSubset | |
| `Stack` (inherited `Vector`) | `equals(Object)`, `toString()` | StackBasics, VectorSubset | |
| `Stack` (inherited `Vector`) | `add(E)`, `addElement(E)`, `get(int)`, `elementAt(int)`, `remove(int)`, `remove(Object)`, `removeElementAt(int)`, `removeAllElements()`, `insertElementAt(E,int)`, `setElementAt(E,int)`, `set(int,E)`, `indexOf(Object)`, `indexOf(Object,int)` | VectorSubset | |
| `Stack` (inherited `Vector`) | `clone()`, all other `Vector` public methods and constructors | | gap: outside the listed `Vector` methods |
| `Vector` | `Vector()` | VectorSubset | |
| `Vector` | other constructors | | gap: outside the listed `Vector` methods |
| `Vector` | `add(E)` | VectorSubset | |
| `Vector` | `add(int,E)` | VectorSubset | |
| `Vector` | `addElement(E)` | VectorSubset | |
| `Vector` | `get(int)` | VectorSubset | |
| `Vector` | `elementAt(int)` | VectorSubset | |
| `Vector` | `size()` | VectorSubset | |
| `Vector` | `isEmpty()` | VectorSubset | |
| `Vector` | `firstElement()` | VectorSubset | |
| `Vector` | `lastElement()` | VectorSubset | |
| `Vector` | `remove(int)` | VectorSubset | |
| `Vector` | `remove(Object)` | VectorSubset | |
| `Vector` | `removeElementAt(int)` | VectorSubset | |
| `Vector` | `removeAllElements()` | VectorSubset | |
| `Vector` | `insertElementAt(E,int)` | VectorSubset | |
| `Vector` | `setElementAt(E,int)` | VectorSubset | |
| `Vector` | `set(int,E)` | VectorSubset | |
| `Vector` | `indexOf(Object)` | VectorSubset | |
| `Vector` | `indexOf(Object,int)` | VectorSubset | |
| `Vector` | `contains(Object)` | VectorSubset | |
| `Vector` | `clear()` | VectorSubset | |
| `Vector` | `iterator()` | VectorSubset | |
| `Vector` | for-each (enhanced `for`) | VectorSubset | |
| `Vector` | `toString()` | VectorSubset | |
| `Vector` | `equals(Object)` | VectorSubset | |
| `Vector` | all other public methods | | gap: outside the listed `Vector` methods (includes `spliterator`, `stream`, serialization) |
| `Collections` | `reverseOrder()` | CollectionsSortedMaps, CollectionsSortedSets | |
| `Collections` | `reverseOrder(Comparator)` | CollectionsSortedMaps | |
| `Collections` | `unmodifiableSortedMap(SortedMap)` | CollectionsSortedMaps | |
| `Collections` | `unmodifiableNavigableMap(NavigableMap)` | CollectionsSortedMaps | |
| `Collections` | `unmodifiableSortedSet(SortedSet)` | CollectionsSortedSets | |
| `Collections` | `unmodifiableNavigableSet(NavigableSet)` | CollectionsSortedSets | |
| `Collections` | `emptySortedMap()` | CollectionsSortedMaps | |
| `Collections` | `emptyNavigableMap()` | CollectionsSortedMaps | |
| `Collections` | `emptySortedSet()` | CollectionsSortedSets | |
| `Collections` | `emptyNavigableSet()` | CollectionsSortedSets | |
| `Collections` | `asLifoQueue(Deque)` | CollectionsNewViews | |
| `Collections` | `newSetFromMap(Map)` | CollectionsNewViews | |
| `Collections` | `newSequencedSetFromMap(SequencedMap)` | CollectionsNewViews | |
| `Collections` | `unmodifiableSequencedMap(SequencedMap)` | CollectionsUnmodifiableSeq | |
| `Collections` | `unmodifiableSequencedSet(SequencedSet)` | CollectionsUnmodifiableSeq | |
