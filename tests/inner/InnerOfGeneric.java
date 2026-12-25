/** JLS 15.9.1, 15.9.3, 4.8: inner classes of generic classes, made with `<>` on another object, in a subclass and on a raw type. */
class Pair<T> { T a; Pair(T a) { this.a = a; }
  class In<U> { U u; In(U u) { this.u = u; } T outer() { return a; } String both() { return a + "/" + u; } } }
class Sub extends Pair<String> { Sub() { super("sub"); } String go() { return new In<>(5).outer().concat("!") + new In<>('c').both(); } }
public class InnerOfGeneric { public static void main(String[] x) {
  Pair<String> p = new Pair<>("p"); Pair<String>.In<Integer> i = p.new In<>(3); int k = i.u; System.out.println(i.outer().length() + k);
  var j = p.new In<Double>(2.5) { String more() { return both() + outer().length() + u.intValue(); } }; System.out.println(j.more());
  System.out.println(new Sub().go());
  Pair raw = p; Object o = raw.new In("r").outer(); System.out.println(o);
  Pair<Integer> bad = (Pair) p; int z = bad.new In<>("q").outer(); } }
