// JLS 4.10.4: the lub of Integer and String is Serializable & Comparable<? ...> & Constable & ConstantDesc.
import java.util.*;
import java.util.stream.*;
class ComparableSerializable {
    public static void main(String[] args) {
        boolean f = args.length == 0;
        var a = f ? 1 : "s";
        var b = f ? "s" : 1;
        System.out.println(a + " " + b);
        var c = f ? 1 : 2.0;
        System.out.println(c);
        var d = f ? Integer.valueOf(1) : Long.valueOf(2);
        System.out.println(d);
        var e = f ? true : "x";
        System.out.println(e);
        System.out.println(a.equals(b) + " " + a.hashCode());
        try {
            System.out.println(Stream.of(1, "a").sorted().toList());
        } catch (ClassCastException ex) {
            System.out.println("cc " + ex.getMessage());
        }
        var map = new TreeMap<Object, Integer>();
        System.out.println(map);
    }
}
