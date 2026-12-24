import java.util.*;

class T3Conditional {
    static <T> T id(T t) { return t; }
    static <T> T pick() { return null; }
    static int prim() { return 1; }
    static void take(Object o) { }
    static void take(long l) { }
    static void test(boolean b, Integer boxed, Long lng, Character ch, List<Integer> list) {
        var a = b ? 1 : boxed;              // int
        var c = b ? boxed : lng;            // long (numeric promotion, both unboxed)
        Object d = b ? 1 : 2.0;             // numeric: double, although the target is Object
        Object e = b ? 1 : "x";             // reference: poly, each arm goes to Object
        var f = b ? 1 : "x";                // reference, standalone: lub
        var g = b ? null : 0;               // Integer
        var h = b ? 'a' : 0;                // char: 0 fits in char
        var i = b ? ch : 0;                 // char
        var j = b ? 'a' : boxed;            // int
        Integer k = b ? pick() : 0;         // pick() returns T, which is not numeric: reference, poly
        int l = b ? list.get(0) : 0;        // list.get returns E: javac?
        var m = b ? list.get(0) : 0;
        var n = b ? id(boxed) : 0;
        take(b ? 1 : boxed);                // standalone int: phase 1 finds take(long)
        take(b ? boxed : boxed);
        List<Integer> o = b ? new ArrayList<>() : List.of();
        var p = b ? new ArrayList<Integer>() : List.of(1);
    }
}
