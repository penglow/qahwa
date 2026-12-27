# Rules for maps and sets

Public members from the Java 25 API documentation of `Map`, `Map.Entry`, `AbstractMap` (with its nested simple entries), `HashMap`, `Set`, `AbstractSet`, `HashSet`, and the methods of `Collections` that concern sets and maps. "Tests" names programs in `tests/maps`; a blank gap cell means a program calls the member. Overloads of `of` are listed together with the arities that are tested. Protected members (`AbstractMap()`, `AbstractMap.clone()`) are not public members and are not listed.

| Class | Member | Tests | Gap |
|---|---|---|---|
| `Map` | `size()` | MapBasics, Order, Views, SubclassMap | |
| `Map` | `isEmpty()` | MapBasics, OwnMap | |
| `Map` | `containsKey(Object)` | MapBasics, OwnKeys, SubclassMap | |
| `Map` | `containsValue(Object)` | MapBasics, SubclassMap | |
| `Map` | `get(Object)` | MapBasics, Order, Compute, SubclassMap | |
| `Map` | `put(K,V)` | MapBasics, Order, SubclassMap | |
| `Map` | `remove(Object)` | MapBasics, Views, SubclassMap | |
| `Map` | `putAll(Map)` | MapBasics, OwnMap | |
| `Map` | `clear()` | MapBasics, Views | |
| `Map` | `keySet()` | Views, Order, CollectionsForMaps | |
| `Map` | `values()` | Views, Compute, CollectionsForMaps | |
| `Map` | `entrySet()` | Views, Entries, Clone | |
| `Map` | `equals(Object)` | MapBasics, NestedMaps, MapArguments | |
| `Map` | `hashCode()` | MapBasics, NestedMaps, Clone | |
| `Map` | `getOrDefault(Object,V)` | Compute, OwnMap | |
| `Map` | `forEach(BiConsumer)` | Compute, ChangedInLoop, Unchangeable | |
| `Map` | `replaceAll(BiFunction)` | Compute, Unchangeable | |
| `Map` | `putIfAbsent(K,V)` | Compute, Unchangeable | |
| `Map` | `remove(Object,Object)` | MapBasics, Unchangeable | |
| `Map` | `replace(K,V)` | Compute, SubclassMap, Unchangeable | |
| `Map` | `replace(K,V,V)` | Compute, SubclassMap, Unchangeable | |
| `Map` | `computeIfAbsent(K,Function)` | Compute, ChangedInLoop, NestedMaps, Anagrams | |
| `Map` | `computeIfPresent(K,BiFunction)` | Compute, ChangedInLoop | |
| `Map` | `compute(K,BiFunction)` | Compute, ChangedInLoop, SubclassMap | |
| `Map` | `merge(K,V,BiFunction)` | Compute, WordCount, SubclassMap | |
| `Map` | `of()` | Unchangeable | |
| `Map` | `of(K,V)` through `of` with 10 pairs (all 10 overloads) | Unchangeable | |
| `Map` | `ofEntries(Entry...)` | Unchangeable | |
| `Map` | `entry(K,V)` | Entries, Unchangeable | |
| `Map` | `copyOf(Map)` | Unchangeable | |
| `Map.Entry` | `getKey()` | Entries | |
| `Map.Entry` | `getValue()` | Entries | |
| `Map.Entry` | `setValue(V)` | Entries | |
| `Map.Entry` | `equals(Object)` | Entries | |
| `Map.Entry` | `hashCode()` | Entries | |
| `Map.Entry` | `comparingByKey()` | Entries | |
| `Map.Entry` | `comparingByValue()` | Entries | |
| `Map.Entry` | `comparingByKey(Comparator)` | Entries | |
| `Map.Entry` | `comparingByValue(Comparator)` | Entries | |
| `Map.Entry` | `copyOf(Entry)` | Entries | |
| `AbstractMap.SimpleEntry` | `SimpleEntry(K,V)` | Entries, Views | |
| `AbstractMap.SimpleEntry` | `SimpleEntry(Map.Entry)` | Entries | |
| `AbstractMap.SimpleEntry` | `getKey()`, `getValue()`, `setValue(V)` | Entries | |
| `AbstractMap.SimpleEntry` | `equals(Object)`, `hashCode()`, `toString()` | Entries | |
| `AbstractMap.SimpleImmutableEntry` | `SimpleImmutableEntry(K,V)` | Entries | |
| `AbstractMap.SimpleImmutableEntry` | `SimpleImmutableEntry(Map.Entry)` | Entries | |
| `AbstractMap.SimpleImmutableEntry` | `getKey()`, `getValue()`, `setValue(V)` | Entries | |
| `AbstractMap.SimpleImmutableEntry` | `equals(Object)`, `hashCode()`, `toString()` | Entries | |
| `AbstractMap` | `size()` | OwnMap | |
| `AbstractMap` | `isEmpty()` | OwnMap | |
| `AbstractMap` | `containsValue(Object)` | OwnMap | |
| `AbstractMap` | `containsKey(Object)` | OwnMap | |
| `AbstractMap` | `get(Object)` | OwnMap | |
| `AbstractMap` | `put(K,V)` | OwnMap | |
| `AbstractMap` | `remove(Object)` | OwnMap | |
| `AbstractMap` | `putAll(Map)` | OwnMap | |
| `AbstractMap` | `clear()` | OwnMap | |
| `AbstractMap` | `keySet()` | OwnMap | |
| `AbstractMap` | `values()` | OwnMap | |
| `AbstractMap` | `entrySet()` | OwnMap | |
| `AbstractMap` | `equals(Object)` | OwnMap, SubclassMap | |
| `AbstractMap` | `hashCode()` | OwnMap, SubclassMap | |
| `AbstractMap` | `toString()` | OwnMap, SubclassMap | |
| `HashMap` | `HashMap()` | Order, SetOrder, SubclassMap | |
| `HashMap` | `HashMap(int)` | Order, ManyEntries | |
| `HashMap` | `HashMap(int,float)` | Order, SetOrder | |
| `HashMap` | `HashMap(Map)` | Order, SubclassMap | |
| `HashMap` | `size()` | MapBasics, Views, SubclassMap | |
| `HashMap` | `isEmpty()` | MapBasics, Views, Clone | |
| `HashMap` | `get(Object)` | MapBasics, Order, SubclassMap | |
| `HashMap` | `containsKey(Object)` | MapBasics, OwnKeys, SubclassMap | |
| `HashMap` | `put(K,V)` | MapBasics, Order, SubclassMap | |
| `HashMap` | `putAll(Map)` | MapBasics, SubclassMap | |
| `HashMap` | `remove(Object)` | MapBasics, Views, SubclassMap | |
| `HashMap` | `clear()` | MapBasics, Views, SubclassMap | |
| `HashMap` | `containsValue(Object)` | MapBasics, Clone, SubclassMap | |
| `HashMap` | `keySet()` | Views, SubclassMap | |
| `HashMap` | `values()` | Views, SubclassMap | |
| `HashMap` | `entrySet()` | Views, Entries, SubclassMap | |
| `HashMap` | `getOrDefault(Object,V)` | Compute, SubclassMap | |
| `HashMap` | `putIfAbsent(K,V)` | Compute, SubclassMap | |
| `HashMap` | `remove(Object,Object)` | MapBasics, SubclassMap | |
| `HashMap` | `replace(K,V)` | Compute, SubclassMap | |
| `HashMap` | `replace(K,V,V)` | Compute, SubclassMap | |
| `HashMap` | `computeIfAbsent(K,Function)` | Compute, ChangedInLoop, NestedMaps | |
| `HashMap` | `computeIfPresent(K,BiFunction)` | Compute, SubclassMap | |
| `HashMap` | `compute(K,BiFunction)` | Compute, ChangedInLoop, SubclassMap | |
| `HashMap` | `merge(K,V,BiFunction)` | Compute, WordCount, SubclassMap | |
| `HashMap` | `forEach(BiConsumer)` | Compute, SubclassMap | |
| `HashMap` | `replaceAll(BiFunction)` | Compute, SubclassMap | |
| `HashMap` | `clone()` | Clone, SubclassMap | |
| `HashMap` | `newHashMap(int)` | Order | |
| `Set` | `size()` | SetBasics, SetOrder | |
| `Set` | `isEmpty()` | SetBasics, OwnMap | |
| `Set` | `contains(Object)` | SetBasics, SetOrder, OwnMap | |
| `Set` | `iterator()` | SetBasics, Views, OwnMap | |
| `Set` | `toArray()` | SetBasics, Views, OwnMap | |
| `Set` | `toArray(T[])` | SetBasics, Views, OwnMap | |
| `Set` | `add(E)` | SetBasics, SetOrder, CollectionsForMaps | |
| `Set` | `remove(Object)` | SetBasics, SetOrder, Views | |
| `Set` | `containsAll(Collection)` | SetBasics, OwnMap, CollectionsForMaps | |
| `Set` | `addAll(Collection)` | SetBasics, OwnMap, CollectionsForMaps | |
| `Set` | `retainAll(Collection)` | SetBasics, Views, OwnMap | |
| `Set` | `removeAll(Collection)` | SetBasics, Views, OwnMap | |
| `Set` | `clear()` | SetBasics, OwnMap, Unchangeable | |
| `Set` | `equals(Object)` | SetBasics, CollectionsForMaps, NestedMaps | |
| `Set` | `hashCode()` | SetBasics, Unchangeable, CollectionsForMaps | |
| `Set` | `spliterator()` | | gap: `spliterator` is not allowed in tests |
| `Set` | `of()` through `of` with 10 elements (all 11 overloads) | Unchangeable | |
| `Set` | `of(E...)` | Unchangeable | |
| `Set` | `copyOf(Collection)` | Unchangeable | |
| `Set` (inherited) | `removeIf(Predicate)` | SetBasics, Views, Unchangeable | |
| `Set` (inherited) | `toArray(IntFunction)` | Views, OwnMap | |
| `Set` (inherited) | `stream()`, `parallelStream()` | | gap: streams are not allowed in tests |
| `Set` (inherited) | `forEach(Consumer)` (from `Iterable`) | SetBasics | |
| `AbstractSet` | `equals(Object)` | OwnMap | |
| `AbstractSet` | `hashCode()` | OwnMap | |
| `AbstractSet` | `removeAll(Collection)` | OwnMap | |
| `AbstractSet` (inherited) | `iterator()`, `size()`, `isEmpty()`, `contains(Object)` | OwnMap | |
| `AbstractSet` (inherited) | `toArray()`, `toArray(T[])`, `toArray(IntFunction)` | OwnMap | |
| `AbstractSet` (inherited) | `add(E)`, `addAll(Collection)` | OwnMap | |
| `AbstractSet` (inherited) | `remove(Object)`, `retainAll(Collection)`, `clear()` | OwnMap | |
| `AbstractSet` (inherited) | `containsAll(Collection)`, `toString()` | OwnMap | |
| `AbstractSet` (inherited) | `removeIf(Predicate)` | SetBasics, Views | |
| `AbstractSet` (inherited) | `stream()`, `parallelStream()` | | gap: streams are not allowed in tests |
| `HashSet` | `HashSet()` | SetBasics | |
| `HashSet` | `HashSet(Collection)` | SetBasics, SetOrder, Clone | |
| `HashSet` | `HashSet(int)` | SetOrder | |
| `HashSet` | `HashSet(int,float)` | SetOrder | |
| `HashSet` | `iterator()` | SetBasics, OwnMap | |
| `HashSet` | `size()` | SetBasics, Clone | |
| `HashSet` | `isEmpty()` | SetBasics, Clone | |
| `HashSet` | `contains(Object)` | SetBasics, SetOrder, Clone | |
| `HashSet` | `add(E)` | SetBasics, SetOrder, Clone | |
| `HashSet` | `remove(Object)` | SetBasics, SetOrder, Clone | |
| `HashSet` | `clear()` | SetBasics | |
| `HashSet` | `clone()` | Clone, SetBasics | |
| `HashSet` | `spliterator()` | | gap: `spliterator` is not allowed in tests |
| `HashSet` | `toArray()` | SetBasics | |
| `HashSet` | `toArray(T[])` | SetBasics | |
| `HashSet` | `newHashSet(int)` | SetOrder | |
| `HashSet` (inherited) | `removeIf(Predicate)` | SetBasics | |
| `HashSet` (inherited) | `forEach(Consumer)` (from `Iterable`) | SetBasics | |
| `HashSet` (inherited) | `toArray(IntFunction)` | Views, OwnMap | |
| `HashSet` (inherited) | `stream()`, `parallelStream()` | | gap: streams are not allowed in tests |
| `Collections` | `EMPTY_SET`, `EMPTY_MAP` fields | Unchangeable | |
| `Collections` | `emptySet()`, `emptyMap()` | Unchangeable, CollectionsForMaps | |
| `Collections` | `singleton(T)` | Unchangeable | |
| `Collections` | `singletonMap(K,V)` | Unchangeable | |
| `Collections` | `unmodifiableCollection(Collection)` | Unchangeable | |
| `Collections` | `unmodifiableSet(Set)` | Unchangeable | |
| `Collections` | `unmodifiableMap(Map)` | Unchangeable | |
| `Collections` | `synchronizedCollection(Collection)` | CollectionsForMaps | |
| `Collections` | `synchronizedSet(Set)` | CollectionsForMaps | |
| `Collections` | `synchronizedMap(Map)` | CollectionsForMaps | |
| `Collections` | `newSetFromMap(Map)` | CollectionsForMaps | |
| `Collections` | `frequency(Collection,Object)` | CollectionsForMaps | |
| `Collections` | `disjoint(Collection,Collection)` | CollectionsForMaps | |
| `Collections` | `addAll(Collection,T...)` | CollectionsForMaps | |
| `Collections` | `max(Collection)` | CollectionsForMaps | |
| `Collections` | `max(Collection,Comparator)` | CollectionsForMaps | |
| `Collections` | `min(Collection)` | CollectionsForMaps | |
| `Collections` | `min(Collection,Comparator)` | CollectionsForMaps | |
| `Collections` | `checkedCollection(Collection,Class)` | | gap: not tested (checked maps free) |
| `Collections` | `checkedSet(Set,Class)` | | gap: not tested (checked maps free) |
| `Collections` | `checkedMap(Map,Class,Class)` | | gap: not tested (checked maps free) |
| `Collections` | `emptySortedSet()`, `emptyNavigableSet()`, `emptySortedMap()`, `emptyNavigableMap()` | | gap: sorted types are outside the allowed library |
| `Collections` | `unmodifiableSortedSet`, `unmodifiableNavigableSet`, `unmodifiableSortedMap`, `unmodifiableNavigableMap` | | gap: sorted types are outside the allowed library |
| `Collections` | `unmodifiableSequencedCollection`, `unmodifiableSequencedSet`, `unmodifiableSequencedMap` | | gap: sequenced types are outside the allowed library |
| `Collections` | `synchronizedSortedSet`, `synchronizedNavigableSet`, `synchronizedSortedMap`, `synchronizedNavigableMap` | | gap: sorted types are outside the allowed library |
| `Collections` | `checkedSortedSet`, `checkedNavigableSet`, `checkedSortedMap`, `checkedNavigableMap` | | gap: sorted types are outside the allowed library |
| `Collections` | `newSequencedSetFromMap(SequencedMap)` | | gap: sequenced maps are outside the allowed library |

`Collections.sort`, `Collections.reverseOrder` and list-only methods of `Collections` are exercised by Entries and CollectionsForMaps but belong to the list tests.
