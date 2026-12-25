// Constructors that only store their parameters, and some that nearly do.
class ConstructorsThatStore {
    static class Node<T> { T item; Node<T> next; Node(T i, Node<T> n) { item = i; next = n; } }
    static class Swap { int a; long b; Swap(long b, int a) { this.b = b; this.a = a + 1; } }
    static class Tail { String s; int n; Tail(String s) { this.s = s; } }
    static class Two { int x, y; Two(int p, int q) { y = q; x = p; } }
    static class Twice { int x, y; Twice(int p, int q) { x = p; y = p; System.out.print(q); } }
    static class Base { int k = 7; } static class Sub extends Base { int z; Sub(int z) { this.z = z; } }
    static class Same { int a; Same(int a) { a = a; } }
    static class Wide { long a; double d; Wide(int a, float d) { this.a = a; this.d = d; } }
    static class Loud { static { System.out.println("Loud"); } int a; Loud(int a) { this.a = a; } static Loud of(int a) { return new Loud(a); } }
    class In { int v; In(int v) { this.v = v; } int sum() { return v + mine; } }
    static class MyNum extends Number { int v; MyNum(int v) { this.v = v; } public int intValue() { return v; } public long longValue() { return v; } public float floatValue() { return v; } public double doubleValue() { return v; } }
    int mine = 5;
    static Two make(int a) { return new Two(a, a * 2); }
    static int z(int a) { System.out.print("<" + a + ">"); return a; }
    public static void main(String[] args) {
        Node<String> n = new Node<>("a", new Node<>("b", null)); System.out.println(n.item + n.next.item + n.next.next);
        Swap s = new Swap(z(1), z(2)); System.out.println(s.a + " " + s.b);
        Tail t = new Tail("q"); System.out.println(t.s + t.n);
        Two w = new Two(z(3), z(4)); System.out.println(w.x + " " + w.y + make(4).y);
        Twice c = new Twice(1, 2); System.out.println(c.x + " " + c.y);
        Sub u = new Sub(3); System.out.println(u.k + " " + u.z);
        System.out.println(new Same(4).a); Wide d = new Wide(3, 1.5f); System.out.println(d.a + " " + d.d);
        System.out.println(Loud.of(9).a + new Loud(2).a);
        System.out.println(new ConstructorsThatStore().new In(4).sum() + new MyNum(6).byteValue());
        int[] e = {1};
        Two bad = new Two(e[0], e[z(5)]);
    }
}
