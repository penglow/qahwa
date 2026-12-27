/* T1 and T2 with lambdas and method references, with small collections of their own. `types.txt` has the types and errors of `javac`. */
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
interface ToInt<T> { int apply(T t); }
interface Eat<T> { void eat(T t); }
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

  static <T, U> Collector<T, ?, Dict<U, Long>> count(Fun<? super T, ? extends U> f) { return null; }
  static void t1(Li<String> words) {
    Dict<Integer, Long> a = words.stream().filter(w -> !w.isEmpty()).collect(groupingBy(w -> w.length(), Tree::new, counting()));
    var b = words.stream().collect(groupingBy(w -> w.length(), Tree::new, counting()));
    var c = words.stream().collect(groupingBy(String::length, Tree::new, counting()));
    Dict<? extends Number, ?> d = words.stream().collect(groupingBy(w -> w.length(), Tree::new, counting()));
    var e = words.stream().map(w -> w.length());
    var f = words.stream().map(w -> w.length()).map(i -> i + 0.5).collect(toList());
    var g = words.stream().collect(groupingBy(w -> w.charAt(0)));
    var h = words.stream().collect(groupingBy(w -> w.charAt(0), Tree::new, mapping(w -> w.length(), toList())));
    Tree<Character, Li<Integer>> i = words.stream().collect(groupingBy(w -> w.charAt(0), Tree::new, mapping(w -> w.length(), toList())));
    var j = words.stream().collect(groupingBy(w -> w.length(), Tree::new, groupingBy(w -> w.charAt(0), Tree::new, counting())));
    Dict<String, Long> k = words.stream().collect(groupingBy(w -> w.length(), Tree::new, counting()));
    Dict<Object, Long> l = words.stream().collect(count(w -> w));
    var m = words.stream().map(w -> words.stream().map(v -> v.length() + w.length()).collect(toList()));
    var n = words.stream().map(w -> of(w, 1)).collect(toList());
    var o = words.stream().map(w -> nope).collect(toList());
    var p = words.stream().map(w -> w.nope()).collect(toList());
    var q = words.stream().collect(groupingBy(w -> of(w), Tree::new, counting()));
    var r = words.stream().map(ArrLi::new).collect(toList());
    var s = words.stream().map(w -> new ArrLi<>(of(w))).collect(toList());
  }
  static <A, B> Li<B> map(Li<A> in, Fun<? super A, ? extends B> f) { return null; }
  static <B> B make(Fun<String, B> f) { return null; }
  static <A> A same(Fun<A, A> f) { return null; }
  static <A, B, C> Fun<A, C> then(Fun<A, B> f, Fun<B, C> g) { return null; }
  static <T, R> R with(T t, Fun<T, R> f) { return null; }
  static void run(Fun<Integer, String> f) { }
  static void run(ToInt<Integer> f) { }
  static void eat(Eat<String> f) { }
  static String target(Object o) { return o.toString(); }
  static Object target(String s) { return s; }
  static void t2(Li<Integer> ints, Li<char[]> chars, boolean x) {
    var a = map(ints, String::valueOf);
    var b = map(chars, String::valueOf);
    var c = make(Integer::valueOf);
    var d = map(ints, Math::abs);
    var e = same(String::valueOf);
    String f = same(String::valueOf);
    run(String::valueOf);
    run(Integer::toString);
    Fun<Integer, String> g = Integer::toString;
    run(y -> String.valueOf(y));
    run((Integer y) -> String.valueOf(y));
    String h = target("");
    run(true ? (y -> String.valueOf(y)) : (Integer y) -> y.toString());
    Fun<Integer, String> i = y -> String.valueOf(y);
    Fun<Integer, String> j = y -> y;
    var k = then((String y) -> y.length(), y -> y + 0.5);
    var l = then(String::length, y -> y + 0.5);
    var m = then(y -> 1, y -> y + 0.5);
    var n = with("a", y -> with(y, z -> z.length() + y.length()));
    var o = with("a", y -> with(1, z -> of(y, z)));
    Fun<String, Fun<Integer, String>> p = y -> z -> y.substring(z);
    eat(y -> y.length());
    eat(String::length);
    Sup<Li<String>> q = ArrLi::new;
    Sup<Li<String>> r = () -> new ArrLi<>();
    var s = map(ints, y -> x ? y : 1.5);
    var t = with(ints, y -> y.get(0));
    var u = with("a", y -> null);
    Fun<String, Integer> v = (y, z) -> 1;
    Sup<String> w = y -> "";
    var B = with(1, y -> { return y; });
  }
}
