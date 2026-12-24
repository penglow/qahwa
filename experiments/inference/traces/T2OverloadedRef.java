import java.util.*;
import java.util.function.*;

class T2OverloadedRef {
    static <A, B> List<B> map(List<A> in, Function<? super A, ? extends B> f) { return null; }
    static <B> B make(Function<String, B> f) { return null; }
    static <A> A same(Function<A, A> f) { return null; }

    static void test(List<Integer> ints, List<char[]> chars) {
        // String.valueOf has nine overloads, so the reference is inexact.
        var a = map(ints, String::valueOf);      // valueOf(Object), after A := Integer
        var b = map(chars, String::valueOf);     // valueOf(char[])
        var c = make(Integer::valueOf);          // valueOf(String); valueOf(String,int) has the wrong arity
        var d = map(ints, Math::abs);            // needs unboxing: phase 2, abs(int)
    }
}
