import java.util.*;
import java.util.function.*;
import java.util.stream.*;

class BadLateMisfits {
    static class P { }
    static String a(P p) { return null; }
    static void pr(char[] o) { }
    static void pr(String o) { }
    static void pr(Object o) { }
    static void ch(char[] c) { }
    static <T> T id(T t) { return t; }
    static <R> R f(Function<P, R> s) { return null; }

    static void m(Stream<P> s) {
        pr(s.collect(Collectors.toCollection(TreeSet::new)));
        ch(f(BadLateMisfits::a));
        ch(f(p -> 1));
        pr(f(BadLateMisfits::a));
        pr(id(f(p -> 1)));
        pr(s.collect(ArrayList::new, ArrayList::add, ArrayList::addAll));
        pr(s.collect(Collectors.collectingAndThen(Collectors.toList(), l -> l.size())));
        pr(s.collect(StringBuilder::new, StringBuilder::append, StringBuilder::append));
    }
}
