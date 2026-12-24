import java.util.*;
import java.util.function.*;

class T2bad {
    static <A> A same(Function<A, A> f) { return null; }
    static void run(Function<Integer, String> f) { }
    static void run(ToIntFunction<Integer> f) { }
    static Object target(String s) { return s; }
    static String target(Object o) { return o.toString(); }
    static void test() {
        same(String::valueOf);          // A has no bound but Object: A := Object, String is a subtype
        String s = same(String::valueOf); // A := String from the target
        run(String::valueOf);           // inexact: not pertinent, both run() are candidates
        run(Integer::toString);         // same, and Integer.toString is ambiguous by itself
        Function<Integer, String> f = Integer::toString; // toString(int) and Integer.toString()
        run(x -> String.valueOf(x));    // implicit lambda: ambiguous
        run((Integer x) -> String.valueOf(x)); // explicit: only Function fits
        String t = target("");         // the String parameter wins, then its Object result fails
        run(true ? (x -> String.valueOf(x)) : (Integer x) -> x.toString());
    }
}
