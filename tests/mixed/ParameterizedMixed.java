// JLS 4.9, 5.5, 15.9.3: intersections of parameterized interfaces, wildcards, and the diamond.
import java.util.*;
import java.io.*;
class ParameterizedMixed {
    interface A<T> { T get(); default String da() { return "A" + get(); } }
    interface B<T> { T get(); default String db() { return "B" + get(); } }
    static class X implements A<String>, B<String> { public String get() { return "x"; } }
    static class Y implements A<String>, B<String> { public String get() { return "y"; } }
    static class Box<T> {
        T v;
        Box(T v) { this.v = v; }
        T get() { return v; }
    }
    public static void main(String[] args) {
        boolean f = args.length == 0;
        var x = f ? new X() : new Y();
        System.out.println(x.get().length() + x.da() + x.db());
        Object o = new X();
        var c = (Comparable<String> & Serializable) "abc";
        System.out.println(c.compareTo("abd") < 0);
        @SuppressWarnings("unchecked")
        var s = (A<String> & B<String>) o;
        System.out.println(s.da() + s.db());
        var b = new Box<>(f ? new X() : new Y());
        System.out.println(b.get().da() + b.get().db());
        var l = new ArrayList<>(List.of(f ? new X() : new Y(), new Y()));
        System.out.println(l.get(0).get() + l.get(1).get());
    }
}
