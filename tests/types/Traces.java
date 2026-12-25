/* The traces T1 to T5 of experiments/inference without lambdas, with small collections of their own. */
interface Coll<E> { Flow<E> stream(); }
interface Li<E> extends Coll<E> { E get(int i); E set(int i, E e); boolean add(E e); }
class ArrLi<E> implements Li<E> {
  ArrLi() { }
  ArrLi(Coll<? extends E> c) { }
  public E get(int i) { return null; }
  public E set(int i, E e) { return null; }
  public boolean add(E e) { return true; }
  public Flow<E> stream() { return null; }
}
interface Dict<K, V> { }
class Tree<K, V> implements Dict<K, V> { }
interface Fun<T, R> { R apply(T t); }
interface Sup<T> { T get(); }
interface Collector<T, A, R> { }
interface Flow<T> {
  <R> Flow<R> map(Fun<? super T, ? extends R> f);
  Flow<T> filter(Fun<? super T, Boolean> f);
  <R, A> R collect(Collector<? super T, A, R> c);
}
class When { }
class Date implements Comparable<Date> { public int compareTo(Date o) { return 0; } }
class Stamp extends Date { }
interface Delayed extends Comparable<Delayed> { }
interface Future<V> extends Delayed { }
abstract class Many<E extends Many<E>> implements Comparable<E> { }
abstract class Color extends Many<Color> { }
class Self<T extends Comparable<T>> { T get() { return null; } }
class Q {
  static <T> Li<T> of() { return null; }
  static <T> Li<T> of(T t) { return null; }
  static <T> Li<T> of(T t, T u) { return null; }
  @SafeVarargs static <T> Li<T> asList(T... t) { return null; }
  static <T, K, D, A, M extends Dict<K, D>> Collector<T, ?, M> groupingBy(Fun<? super T, ? extends K> f, Sup<M> s, Collector<? super T, A, D> d) { return null; }
  static <T, K> Collector<T, ?, Dict<K, Li<T>>> groupingBy(Fun<? super T, ? extends K> f) { return null; }
  static <T> Collector<T, ?, Long> counting() { return null; }
  static <T> Collector<T, ?, Li<T>> toList() { return null; }
  static <T, U, A, R> Collector<T, ?, R> mapping(Fun<? super T, ? extends U> f, Collector<? super U, A, R> d) { return null; }
  static <T extends Object & Comparable<? super T>> T max(Coll<? extends T> c) { return null; }
  static <T extends Comparable<? super T>> void sort(Li<T> c) { }

  static void t1(Li<String> words, Fun<String, Integer> length, Fun<Object, Boolean> full, Sup<Tree<Integer, Long>> tree) {
    Dict<Integer, Long> a = words.stream().filter(full).collect(groupingBy(length, tree, counting()));
    var b = words.stream().collect(groupingBy(length, tree, counting()));
    Dict<? extends Number, ?> c = words.stream().collect(groupingBy(length, tree, counting()));
    var d = words.stream().collect(groupingBy(length));
    var e = words.stream().map(length).collect(toList());
    Li<Integer> f = words.stream().map(length).collect(toList());
    var g = words.stream().collect(mapping(length, toList()));
    Li<Number> h = words.stream().map(length).collect(toList());
    var i = groupingBy(length, tree, counting());
    var j = toList();
    var k = mapping(length, counting());
    Dict<String, Long> l = words.stream().collect(groupingBy(length, tree, counting()));
    Tree<Integer, Integer> m = words.stream().collect(groupingBy(length, tree, counting()));
  }

  static <A, B> Li<B> map(Li<A> in, Fun<? super A, ? extends B> f) { return null; }
  static <B> B make(Fun<String, B> f) { return null; }
  static <A> A same(Fun<A, A> f) { return null; }
  static void run(Fun<Integer, String> f) { }
  static void run(Sup<Integer> f) { }
  static void t2(Li<Integer> ints, Li<char[]> chars, Fun<Object, String> text, Fun<char[], String> join, Fun<String, String> up, Fun<Integer, String> show) {
    var a = map(ints, text);
    var b = map(chars, join);
    var c = make(up);
    var d = map(ints, join);
    var e = same(up);
    var f = same(text);
    Object g = same(show);
    CharSequence h = same(up);
    run(show);
    run(up);
    Li<Object> i = map(ints, text);
    Li<Integer> j = map(ints, text);
  }

  static <T> T id(T t) { return t; }
  static <T> T pick() { return null; }
  static int prim() { return 1; }
  static int take(Object o) { return 0; }
  static long take(long l) { return 0; }
  static void t3(boolean b, Integer boxed, Long lng, Character ch, Li<Integer> list) {
    var a = b ? 1 : boxed;
    var c = b ? boxed : lng;
    Object d = b ? 1 : 2.0;
    Object e = b ? 1 : "x";
    var f = b ? 1 : "x";
    var g = b ? null : 0;
    var h = b ? 'a' : 0;
    var i = b ? ch : 0;
    var j = b ? 'a' : boxed;
    Integer k = b ? pick() : 0;
    int l = b ? list.get(0) : 0;
    var m = b ? list.get(0) : 0;
    var n = b ? id(boxed) : 0;
    var o = take(b ? 1 : boxed);
    var p = take(b ? boxed : boxed);
    Li<Integer> q = b ? new ArrLi<>() : of();
    var r = b ? new ArrLi<Integer>() : of(1);
    var s = b ? new ArrLi<>() : of(1);
    var t = b ? pick() : 0;
    var u = take(b ? pick() : 0);
    var v = take(b ? id(1) : 0);
    long w = b ? id(1) : 0;
    String x = b ? id(1) : "x";
    Li<Number> y = b ? of(1) : of(2.0);
    Li<Number> z = b ? of(1) : list;
    var A = b ? of(1) : of("x");
    var B = id(b ? id(1) : prim());
    var C = id(b ? 1 : "x");
    var D = id(b ? null : prim());
    byte E = b ? 1 : id((byte) 2);
    var F = b ? prim() : id('c');
    switch (0) { case 0: var G = b ? id(id(1)) : 2.0; }
  }

  static <T extends Comparable<T>> T strict(Coll<T> c) { return null; }
  static <T extends Comparable<? super T>> T loose(Coll<? extends T> c) { return null; }
  static <E extends Many<E>> E first(Class<E> c) { return null; }
  static void t4(Li<Integer> ints, Li<Stamp> dates, Li<? extends Integer> wild, Li<Future<?>> futures, Class<Color> color, Color red, Li<When> plain, Li<Comparable<?>> any) {
    var a = max(ints);
    var b = max(dates);
    var c = loose(dates);
    var d = max(wild);
    var e = max(futures);
    var f = first(color);
    sort(dates);
    var g = max(of(1, 2));
    var h = asList(1, 2.0);
    var i = asList(1, "x");
    var j = of(red, 1);
    Li<Number> k = asList(1, 2.0);
    strict(dates);
    max(plain);
    sort(plain);
    max(any);
    max(of(1, "x"));
    Stamp l = max(dates);
    Date m = max(dates);
    var n = max(new ArrLi<>(dates));
    var o = new ArrLi<>(asList(1, 'c'));
    Li<Comparable<?>> p = asList(1, "x");
    var q = asList(asList(1), asList("x"));
    var r = asList(ints, dates);
    var s = asList(null, 1);
    var t = asList(1, new int[0]);
    var u = asList(new int[0], new Integer[0]);
    var v = asList(new Integer[0]);
    var w = asList(new int[0]);
    var x = strict(ints);
    Li<Object> y = asList(ints, 1);
  }

  static <T> void swapHelper(Li<T> l, int i, int j) { l.set(i, l.set(j, l.get(i))); }
  static void swap(Li<?> l, int i, int j) { swapHelper(l, i, j); }
  static <T> Li<T> copy(Li<T> l) { return l; }
  static <T> T one(Li<T> l) { return null; }
  static <T> Li<Li<T>> nest(Li<T> l) { return null; }
  static <K extends Comparable<K>> K key(Dict<K, ?> m) { return null; }
  static <T> void both(Li<T> a, Li<T> b) { }
  static <T> void move(Li<T> l, T t) { }
  static <T> void deep(Li<Li<T>> l) { }
  static void t5(Li<?> any, Li<? extends Number> num, Li<? super Integer> sup, Dict<? extends Comparable<?>, ?> m, Self<?> self, Li<?> y, Li<Li<?>> z) {
    swapHelper(any, 0, 1);
    var a = copy(num);
    var b = one(num);
    var c = one(sup);
    var d = nest(num);
    var e = num.get(0);
    Li<? extends Number> f = copy(num);
    var g = num.getClass();
    var h = self.get();
    Sup<? extends Number> s = null;
    both(any, y);
    both(any, any);
    any.add(any.get(0));
    move(any, any.get(0));
    deep(z);
    key(m);
    var i = copy(any).get(0);
    var j = copy(copy(num));
    var k = one(nest(sup));
    var l = asList(num, sup);
    var n = asList(num.get(0), sup.get(0));
    move(sup, 1);
    move(num, 1);
    Li<Li<? extends Number>> o = nest(num);
    Li<? extends Li<? extends Number>> p = nest(num);
    var q = new ArrLi<>(num);
    var r = new ArrLi<>(any).get(0);
  }
}
