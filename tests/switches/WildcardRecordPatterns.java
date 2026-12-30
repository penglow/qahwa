import java.util.*;
public class WildcardRecordPatterns {
    record Box<T>(T value) { } record Pair<A, B>(A a, B b) { }
    sealed interface R<T> permits Ok, Err { } record Ok<T>(T v) implements R<T> { } record Err<T>(String m) implements R<T> { }
    static String f(Object o) { return switch (o) { case Box<?>(Box<?>(var v)) -> "bb" + v; case Box<?>(String s) -> "s" + s.length(); case Box<?>(var v) when v != null -> "b" + v.hashCode(); case Pair<?, ?>(var a, Integer i) -> a + ":" + (i + 1); case Pair(var a, var b) -> a + "," + b; default -> "?"; }; }
    static <T extends Comparable<T>> String g(R<T> r) { return switch (r) { case Ok<T>(var v) -> "" + v.compareTo(v); case Err<T>(var m) -> m; }; }
    static String h(R<? extends Number> r) { return switch (r) { case Ok(var v) -> "" + v.intValue(); case Err(var m) -> m; }; }
    static int k(List<? extends Box<? extends CharSequence>> l) { int n = 0; for (var b : l) if (b instanceof Box<? extends CharSequence>(var c)) n += c.length(); return n; }
    public static void main(String[] args) {
        for (Object o : new Object[]{new Box<>(new Box<>(1)), new Box<>("abc"), new Box<>(7), new Box<>(null), new Pair<>("x", 3), new Pair<>("x", null), 1}) System.out.println(f(o));
        System.out.println(g(new Ok<>(3)) + g(new Err<String>("e")) + h(new Ok<>(2.5)) + h(new Err<>("z")) + k(List.of(new Box<>("ab"), new Box<>(new StringBuilder("cde")))));
        if ((Object) new Box<>(1) instanceof Box<?>(Integer i) && i > 0) System.out.println(i);
    }
}
