public class B { int x = 1; static class In {} }
interface Sh { default String n() { return getClass().getName(); } }
private static class P implements Sh {}
record_ r() { return new record_(); }
static class record_ {}
void main() {
    System.out.println(new B().getClass().getName() + " " + new B.In().getClass().getName() + " " + new P().n() + " " + r().getClass().getName());
    B b = new B();
    System.out.println(b.x);
}
