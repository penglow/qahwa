// Constructors that store a parameter as another type than its own.
class StoresThatConvert {
    static class Out { int v; Out(Integer x) { v = x; } }
    static class Wider { long v; Wider(Integer x) { v = x; } }
    static class In { Integer v; In(int x) { v = x; } }
    static class InObject { Object v; InObject(char x) { v = x; } }
    static class FromChar { double v; FromChar(Character x) { v = x; } }
    static class Long2 { long v; Long2(int x) { v = x; } }
    static class Narrow { byte v; Narrow(int x) { v = (byte) x; } }
    static class Up<T extends Number> { Number v; Up(T x) { v = x; } }
    interface I { }
    static class C implements I { }
    static class Mixed<T extends Object & I> { I v; Mixed(T t) { v = t; } }
    static Out out(Integer x) { return new Out(x); }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void main(String[] args) {
        System.out.println(new Out(5).v + " " + new Wider(6).v + " " + new In(7).v + " " + new InObject('c').v);
        System.out.println(new FromChar('a').v + " " + new Long2(8).v + " " + new Narrow(300).v + " " + new Up<>(2.5).v);
        System.out.println(new Mixed<C>(new C()).v != null);
        System.out.println(out(9).v);
        if (args.length == 0) {
            Mixed raw = new Mixed("text");
            System.out.println("stored " + raw.v);
        }
    }
}
